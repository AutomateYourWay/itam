package com.itam.itam.auth;

import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
import com.itam.itam.auth.dto.MfaCodeRequest;
import com.itam.itam.auth.dto.MfaSetupResponse;
import com.itam.itam.auth.dto.MfaVerifyResponse;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.user.User;
import com.itam.itam.user.UserRepository;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Authenticator-app MFA setup and verification service. */
@Service
@Transactional(readOnly = true)
public class MfaService {

    private static final int TOTP_DIGITS = 6;
    private static final long TOTP_STEP_SECONDS = 30L;
    private static final int GCM_TAG_BITS = 128;
    private static final int GCM_IV_BYTES = 12;
    private static final String ENCRYPTED_SECRET_PREFIX = "v1:";
    private static final char[] BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties authProperties;
    private final AuditLogService auditLogService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Clock clock;

    public MfaService(
            final UserRepository userRepository,
            final PasswordEncoder passwordEncoder,
            final AuthProperties authProperties,
            final AuditLogService auditLogService,
            final Clock clock
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authProperties = authProperties;
        this.auditLogService = auditLogService;
        this.clock = clock;
    }

    @Transactional
    public MfaSetupResponse setup(final AuthenticatedUser authenticatedUser) {
        final User user = requireUser(authenticatedUser);
        final String secret = generateSecret();
        user.stageMfaSecret(encryptSecret(secret));
        final String issuer = "ITAM";
        final String otpauth = "otpauth://totp/%s:%s?secret=%s&issuer=%s"
                .formatted(issuer, user.getEmail(), secret, issuer);
        auditMfaChange(user, "MFA_SETUP_STARTED", false);
        return new MfaSetupResponse(secret, otpauth, otpauth);
    }

    @Transactional
    public MfaVerifyResponse verify(
            final AuthenticatedUser authenticatedUser,
            final MfaCodeRequest request
    ) {
        final User user = requireUser(authenticatedUser);
        final String secret = user.getMfaSecret() == null
                ? generateSecret()
                : decryptSecret(user.getMfaSecret());
        if (!verifyTotp(secret, normalizeCode(request.code()))) {
            throw new BadRequestException("Invalid MFA code");
        }
        final List<String> recoveryCodes = generateRecoveryCodes();
        user.enableMfa(
                encryptSecret(secret),
                String.join(",", recoveryCodes.stream().map(passwordEncoder::encode).toList())
        );
        auditMfaChange(user, "MFA_ENABLED", true);
        return new MfaVerifyResponse(true, recoveryCodes);
    }

    @Transactional
    public MfaVerifyResponse disable(
            final AuthenticatedUser authenticatedUser,
            final MfaCodeRequest request
    ) {
        final User user = requireUser(authenticatedUser);
        if (!verifyCode(user, request.code())) {
            throw new BadRequestException("Invalid MFA code");
        }
        user.disableMfa();
        auditMfaChange(user, "MFA_DISABLED", false);
        return new MfaVerifyResponse(false, List.of());
    }

    public boolean verifyCode(User user, String code) {
        if (!user.isMfaEnabled() || code == null) {
            return false;
        }
        final String normalizedCode = normalizeCode(code);
        if (user.getMfaSecret() != null
                && verifyTotp(decryptSecret(user.getMfaSecret()), normalizedCode)) {
            return true;
        }
        return user.getRecoveryCodes() != null
                && java.util.Arrays.stream(user.getRecoveryCodes().split(","))
                        .anyMatch(hash -> passwordEncoder.matches(normalizedCode, hash));
    }

    private User requireUser(AuthenticatedUser authenticatedUser) {
        TenantContext.requireTenantId();
        return userRepository.findById(authenticatedUser.userId()).orElseThrow(
                () -> new ResourceNotFoundException("User not found: " + authenticatedUser.userId())
        );
    }

    private void auditMfaChange(final User user, final String event, final boolean enabled) {
        auditLogService.log(
                AuditAction.UPDATE,
                AuditResourceType.AUTH,
                user.getId(),
                user.getEmail(),
                null,
                java.util.Map.of("event", event, "mfaEnabled", enabled)
        );
    }

    private String generateSecret() {
        byte[] bytes = new byte[20];
        secureRandom.nextBytes(bytes);
        return base32(bytes);
    }

    private List<String> generateRecoveryCodes() {
        return java.util.stream.IntStream.range(0, 8).mapToObj(index -> {
            byte[] bytes = new byte[6];
            secureRandom.nextBytes(bytes);
            return HexFormat.of().formatHex(bytes);
        }).toList();
    }

    private boolean verifyTotp(String secret, String code) {
        if (code == null || !code.matches("\\d{6}")) {
            return false;
        }
        long counter = clock.instant().getEpochSecond() / TOTP_STEP_SECONDS;
        return java.util.stream.LongStream.of(counter - 1, counter, counter + 1)
                .anyMatch(value -> code.equals(totp(secret, value)));
    }

    private String normalizeCode(String code) {
        return code.trim().replace(" ", "").replace("-", "");
    }

    private String totp(String secret, long counter) {
        try {
            byte[] key = base32Decode(secret);
            byte[] counterBytes = ByteBuffer.allocate(Long.BYTES).putLong(counter).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(counterBytes);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24) | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8) | (hash[offset + 3] & 0xFF);
            return String.format("%0" + TOTP_DIGITS + "d", binary % 1_000_000);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to verify MFA code", ex);
        }
    }

    private String base32(byte[] bytes) {
        StringBuilder encoded = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte value : bytes) {
            buffer = (buffer << 8) | (value & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                encoded.append(BASE32_ALPHABET[(buffer >> (bitsLeft - 5)) & 0x1F]);
                bitsLeft -= 5;
            }
        }
        if (bitsLeft > 0) {
            encoded.append(BASE32_ALPHABET[(buffer << (5 - bitsLeft)) & 0x1F]);
        }
        return encoded.toString();
    }

    private byte[] base32Decode(String value) {
        int buffer = 0;
        int bitsLeft = 0;
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        for (char character : value.toUpperCase(java.util.Locale.ROOT).toCharArray()) {
            if (character == '=') {
                break;
            }
            int index = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".indexOf(character);
            if (index < 0) {
                continue;
            }
            buffer = (buffer << 5) | index;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                output.write((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return output.toByteArray();
    }

    private String encryptSecret(String secret) {
        try {
            byte[] iv = new byte[GCM_IV_BYTES];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8));
            return ENCRYPTED_SECRET_PREFIX + Base64.getEncoder().encodeToString(iv) + ":"
                    + Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to encrypt MFA secret", ex);
        }
    }

    private String decryptSecret(String storedSecret) {
        if (!storedSecret.startsWith(ENCRYPTED_SECRET_PREFIX)) {
            return storedSecret;
        }
        try {
            String[] parts = storedSecret.substring(ENCRYPTED_SECRET_PREFIX.length()).split(":");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    secretKey(),
                    new GCMParameterSpec(GCM_TAG_BITS, Base64.getDecoder().decode(parts[0]))
            );
            return new String(
                    cipher.doFinal(Base64.getDecoder().decode(parts[1])),
                    StandardCharsets.UTF_8
            );
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to decrypt MFA secret", ex);
        }
    }

    private SecretKeySpec secretKey() throws java.security.NoSuchAlgorithmException {
        byte[] key = MessageDigest.getInstance("SHA-256")
                .digest(authProperties.jwt().secret().getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(key, "AES");
    }
}
