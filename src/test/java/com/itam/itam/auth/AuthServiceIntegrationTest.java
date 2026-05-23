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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthServiceIntegrationTest {

    @Autowired
    private TenantService tenantService;

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtService jwtService;

    @LocalServerPort
    private int port;

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void signIn_whenCredentialsAreValid_returnsBearerTokenAndCurrentUser() {
        final TenantSignupResponse signup = signupTenantAdmin();

        final SignInResponse response = authService.signIn(
                new SignInRequest(
                        signup.tenant().subdomain(),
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
                                signup.tenant().subdomain(),
                                "owner-auth@example.test",
                                "wrong-password"
                        )
                )
        ).isInstanceOf(AuthenticationFailedException.class).hasMessage("Invalid email or password");
    }

    @Test
    void signIn_whenStaleBearerHeaderIsPresent_stillAuthenticatesPublicRoute() {
        final TenantSignupResponse signup = signupTenantAdmin();
        final String body = """
                {
                  "subdomain": "%s",
                  "email": "owner-auth@example.test",
                  "password": "correct-horse-battery-staple"
                }
                """.formatted(signup.tenant().subdomain());
        final HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/v1/auth/sign-in"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer not-a-valid-token")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();

        final HttpResponse<String> response = send(request);

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.body()).contains("\"accessToken\"");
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

    private HttpResponse<String> send(final HttpRequest request) {
        try {
            return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("HTTP request failed", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP request was interrupted", ex);
        }
    }
}
