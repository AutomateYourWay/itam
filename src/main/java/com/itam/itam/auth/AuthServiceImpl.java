package com.itam.itam.auth;

import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
import com.itam.itam.auth.JwtService.TokenIssue;
import com.itam.itam.auth.dto.SignInRequest;
import com.itam.itam.auth.dto.SignInResponse;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import com.itam.itam.tenant.TenantStatus;
import com.itam.itam.user.User;
import com.itam.itam.user.UserRepository;
import com.itam.itam.user.UserStatus;
import com.itam.itam.user.dto.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default authentication service backed by tenant-scoped users and JWTs. */
@Service
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private static final String BEARER_TOKEN_TYPE = "Bearer";
    private static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final MfaService mfaService;

    public AuthServiceImpl(
            final TenantRepository tenantRepository,
            final UserRepository userRepository,
            final PasswordEncoder passwordEncoder,
            final JwtService jwtService,
            final AuditLogService auditLogService,
            final MfaService mfaService
    ) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
        this.mfaService = mfaService;
    }

    @Override
    public SignInResponse signIn(final SignInRequest request) {
        return signInSession(request).response();
    }

    @Override
    public AuthSession signInSession(final SignInRequest request) {
        final Tenant tenant = tenantRepository.findBySubdomainIgnoreCase(request.subdomain())
                .orElseThrow(() -> new AuthenticationFailedException(INVALID_CREDENTIALS));
        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new AuthenticationFailedException(INVALID_CREDENTIALS);
        }

        final java.util.Optional<Tenant> previousTenant = TenantContext.getTenant();
        try {
            TenantContext.setTenant(tenant);
            final User user = userRepository.findByEmailIgnoreCase(request.email())
                    .orElseThrow(() -> new AuthenticationFailedException(INVALID_CREDENTIALS));
            ensureCanSignIn(user, request.password());
            ensureMfaSatisfied(user, request.mfaCode());
            auditLogService.logUser(
                    tenant.getId(),
                    user.getId(),
                    AuditAction.LOGIN,
                    AuditResourceType.AUTH,
                    user.getId(),
                    user.getEmail(),
                    null,
                    java.util.Map.of("email", user.getEmail())
            );
            return createAuthSession(user);
        } finally {
            previousTenant.ifPresentOrElse(TenantContext::setTenant, TenantContext::clear);
        }
    }

    @Override
    public AuthSession refreshSession(final AuthenticatedUser authenticatedUser) {
        final Tenant tenant = tenantRepository.findById(authenticatedUser.tenantId()).orElseThrow(
                () -> new AuthenticationFailedException("Refresh session is no longer valid")
        );
        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new AuthenticationFailedException("Refresh session is no longer valid");
        }

        final java.util.Optional<Tenant> previousTenant = TenantContext.getTenant();
        try {
            TenantContext.setTenant(tenant);
            final User user = userRepository.findById(authenticatedUser.userId()).orElseThrow(
                    () -> new AuthenticationFailedException("Refresh session is no longer valid")
            );
            if (user.getStatus() != UserStatus.ACTIVE) {
                throw new AuthenticationFailedException("Refresh session is no longer valid");
            }
            return createAuthSession(user);
        } finally {
            previousTenant.ifPresentOrElse(TenantContext::setTenant, TenantContext::clear);
        }
    }

    @Override
    public UserResponse currentUser(final AuthenticatedUser authenticatedUser) {
        final Tenant tenant = tenantRepository.findById(authenticatedUser.tenantId()).orElseThrow(
                () -> new ResourceNotFoundException(
                        "Tenant not found: " + authenticatedUser.tenantId()
                )
        );
        final java.util.Optional<Tenant> previousTenant = TenantContext.getTenant();
        try {
            TenantContext.setTenant(tenant);
            return userRepository.findById(authenticatedUser.userId()).map(UserResponse::from)
                    .orElseThrow(
                            () -> new ResourceNotFoundException(
                                    "User not found: " + authenticatedUser.userId()
                            )
                    );
        } finally {
            previousTenant.ifPresentOrElse(TenantContext::setTenant, TenantContext::clear);
        }
    }

    private void ensureCanSignIn(final User user, final String password) {
        final boolean invalidPassword = !passwordEncoder.matches(password, user.getPasswordHash());
        if (invalidPassword || user.getStatus() != UserStatus.ACTIVE) {
            throw new AuthenticationFailedException(INVALID_CREDENTIALS);
        }
    }

    private void ensureMfaSatisfied(final User user, final String code) {
        if (!user.isMfaEnabled()) {
            return;
        }
        if (code == null || code.isBlank()) {
            throw new AuthenticationFailedException("MFA code is required");
        }
        if (!mfaService.verifyCode(user, code)) {
            throw new AuthenticationFailedException("Invalid MFA code");
        }
    }

    private AuthSession createAuthSession(final User user) {
        final TokenIssue accessTokenIssue = jwtService.issueAccessToken(user);
        final TokenIssue refreshTokenIssue = jwtService.issueRefreshToken(user);
        return new AuthSession(
                new SignInResponse(
                        BEARER_TOKEN_TYPE,
                        accessTokenIssue.token(),
                        accessTokenIssue.expiresAt(),
                        UserResponse.from(user)
                ),
                refreshTokenIssue.token()
        );
    }
}
