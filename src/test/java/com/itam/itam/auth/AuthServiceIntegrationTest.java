package com.itam.itam.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.itam.itam.auth.dto.SignInRequest;
import com.itam.itam.auth.dto.SignInResponse;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.tenant.TenantService;
import com.itam.itam.tenant.dto.TenantSignupRequest;
import com.itam.itam.tenant.dto.TenantSignupResponse;
import com.itam.itam.user.dto.UserResponse;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AuthServiceIntegrationTest {

    @Autowired
    private TenantService tenantService;

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtService jwtService;

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void signIn_whenCredentialsAreValid_returnsBearerTokenAndCurrentUser() {
        final TenantSignupResponse signup = signupTenantAdmin();

        final SignInResponse response = authService.signIn(
                new SignInRequest(
                        signup.tenant().id(),
                        "owner-auth@example.test",
                        "correct-horse-battery-staple"
                )
        );
        final AuthenticatedUser authenticatedUser = jwtService
                .parseAccessToken(response.accessToken());
        final UserResponse currentUser = authService.currentUser(authenticatedUser);

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.expiresAt()).isNotNull();
        assertThat(response.user().id()).isEqualTo(signup.user().id());
        assertThat(authenticatedUser.tenantId()).isEqualTo(signup.tenant().id());
        assertThat(authenticatedUser.userId()).isEqualTo(signup.user().id());
        assertThat(currentUser.email()).isEqualTo("owner-auth@example.test");
    }

    @Test
    void signIn_whenPasswordIsInvalid_throwsAuthenticationFailedException() {
        final TenantSignupResponse signup = signupTenantAdmin();

        assertThatThrownBy(
                () -> authService.signIn(
                        new SignInRequest(
                                signup.tenant().id(),
                                "owner-auth@example.test",
                                "wrong-password"
                        )
                )
        ).isInstanceOf(AuthenticationFailedException.class).hasMessage("Invalid email or password");
    }

    private TenantSignupResponse signupTenantAdmin() {
        final String subdomain = "auth-" + UUID.randomUUID();
        return tenantService.signup(
                new TenantSignupRequest(
                        "Auth Company",
                        subdomain,
                        "owner-auth@example.test",
                        "Ada",
                        "Admin",
                        "correct-horse-battery-staple",
                        "+491234567"
                )
        );
    }
}
