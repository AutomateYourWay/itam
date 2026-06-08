package com.itam.itam.auth;

import com.itam.itam.user.User;
import com.itam.itam.user.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Set;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/**
 * Issues and validates signed access tokens for stateless API authentication.
 */
@Service
public class JwtService {

    private static final String TENANT_ID_CLAIM = "tenant_id";
    private static final String EMAIL_CLAIM = "email";
    private static final String ROLE_CLAIM = "role";
    private static final String TOKEN_TYPE_CLAIM = "typ";
    private static final String ACCESS_TOKEN_TYPE = "access";
    private static final String REFRESH_TOKEN_TYPE = "refresh";
    private static final Duration DEFAULT_REFRESH_TOKEN_TTL = Duration.ofDays(7);

    private final AuthProperties authProperties;
    private final Clock clock;
    private final SecretKey secretKey;

    public JwtService(final AuthProperties authProperties, final Clock clock) {
        this.authProperties = authProperties;
        this.clock = clock;
        this.secretKey = createSecretKey(authProperties.jwt().secret());
    }

    /** Creates a short-lived bearer access token for an active user. */
    public TokenIssue issueAccessToken(final User user) {
        return issueToken(user, ACCESS_TOKEN_TYPE, authProperties.jwt().accessTokenTtl());
    }

    /** Creates a longer-lived refresh token for browser session renewal. */
    public TokenIssue issueRefreshToken(final User user) {
        return issueToken(user, REFRESH_TOKEN_TYPE, refreshTokenTtl());
    }

    private TokenIssue issueToken(final User user, final String tokenType, final Duration ttl) {
        final Instant issuedAt = clock.instant();
        final Instant expiresAt = issuedAt.plus(ttl);
        final String token = Jwts.builder().issuer(authProperties.jwt().issuer()).audience()
                .add(authProperties.jwt().audience()).and().subject(user.getId().toString())
                .issuedAt(Date.from(issuedAt)).expiration(Date.from(expiresAt))
                .claim(TOKEN_TYPE_CLAIM, tokenType)
                .claim(TENANT_ID_CLAIM, user.getTenantId().toString())
                .claim(EMAIL_CLAIM, user.getEmail()).claim(ROLE_CLAIM, user.getRole().name())
                .signWith(secretKey, Jwts.SIG.HS256).compact();
        return new TokenIssue(token, expiresAt);
    }

    /** Validates a bearer access token and returns its authenticated identity. */
    public AuthenticatedUser parseAccessToken(final String token) {
        return parseToken(token, ACCESS_TOKEN_TYPE);
    }

    /** Validates a refresh token and returns the identity that may renew access. */
    public AuthenticatedUser parseRefreshToken(final String token) {
        return parseToken(token, REFRESH_TOKEN_TYPE);
    }

    private AuthenticatedUser parseToken(final String token, final String expectedTokenType) {
        try {
            final Claims claims = Jwts.parser().verifyWith(secretKey)
                    .requireIssuer(authProperties.jwt().issuer())
                    .require(TOKEN_TYPE_CLAIM, expectedTokenType).build().parseSignedClaims(token)
                    .getPayload();
            ensureAudience(claims);
            return new AuthenticatedUser(
                    UUID.fromString(claims.getSubject()),
                    UUID.fromString(claims.get(TENANT_ID_CLAIM, String.class)),
                    claims.get(EMAIL_CLAIM, String.class),
                    UserRole.valueOf(claims.get(ROLE_CLAIM, String.class))
            );
        } catch (IllegalArgumentException | JwtException ex) {
            throw new AuthenticationFailedException(
                    "Invalid or expired " + expectedTokenType + " token"
            );
        }
    }

    private void ensureAudience(final Claims claims) {
        final Set<String> audience = claims.getAudience();
        if (audience == null || !audience.contains(authProperties.jwt().audience())) {
            throw new AuthenticationFailedException("Invalid access token audience");
        }
    }

    private SecretKey createSecretKey(final String configuredSecret) {
        final byte[] keyBytes = decodeSecret(configuredSecret.trim());
        try {
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (WeakKeyException ex) {
            throw new IllegalStateException(
                    "ITAM_JWT_SECRET resolved to " + (keyBytes.length * Byte.SIZE)
                            + " bits, but HS256 requires at least 256 bits. Generate a valid secret with: "
                            + "openssl rand -base64 32",
                    ex
            );
        }
    }

    private byte[] decodeSecret(final String configuredSecret) {
        try {
            return Base64.getDecoder().decode(configuredSecret);
        } catch (IllegalArgumentException ex) {
            return configuredSecret.getBytes(StandardCharsets.UTF_8);
        }
    }

    private Duration refreshTokenTtl() {
        final Duration configuredMaxAge = authProperties.cookie().maxAge();
        return configuredMaxAge == null ? DEFAULT_REFRESH_TOKEN_TTL : configuredMaxAge;
    }

    /** Access token value and expiry returned to browser clients. */
    public record TokenIssue(String token, Instant expiresAt) {}
}
