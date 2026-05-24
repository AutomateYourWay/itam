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
import java.util.List;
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
        final HttpRequest request = HttpRequest.newBuilder().uri(apiUri("/v1/auth/sign-in"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer not-a-valid-token")
                .POST(HttpRequest.BodyPublishers.ofString(signInBody(signup))).build();

        final HttpResponse<String> response = send(request);

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.body()).contains("\"accessToken\"");
    }

    @Test
    void signIn_whenCredentialsAreValid_includesHttpOnlyAuthCookie() {
        final TenantSignupResponse signup = signupTenantAdmin();

        final HttpResponse<String> response = signInOverHttp(signup);
        final String setCookie = firstHeader(response, "Set-Cookie");

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.body()).contains("\"accessToken\"");
        assertThat(setCookie).contains("ITAM_AUTH=");
        assertThat(setCookie).contains("Max-Age=604800");
        assertThat(setCookie).contains("HttpOnly");
        assertThat(setCookie).contains("Path=/");
        assertThat(setCookie).contains("SameSite=Lax");
    }

    @Test
    void me_whenAuthCookieIsPresent_returnsCurrentUser() {
        final TenantSignupResponse signup = signupTenantAdmin();
        final String cookie = cookieHeaderValue(firstHeader(signInOverHttp(signup), "Set-Cookie"));
        final HttpRequest request = HttpRequest.newBuilder().uri(apiUri("/v1/auth/me"))
                .header("Cookie", cookie).GET().build();

        final HttpResponse<String> response = send(request);

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.body()).contains("\"email\":\"owner-auth@example.test\"");
        assertThat(response.body()).contains(signup.user().id().toString());
    }

    @Test
    void me_whenBearerTokenIsPresent_returnsCurrentUser() {
        final TenantSignupResponse signup = signupTenantAdmin();
        final SignInResponse signInResponse = authService.signIn(
                new SignInRequest(
                        signup.tenant().subdomain(),
                        "owner-auth@example.test",
                        "correct-horse-battery-staple"
                )
        );
        final HttpRequest request = HttpRequest.newBuilder().uri(apiUri("/v1/auth/me"))
                .header("Authorization", "Bearer " + signInResponse.accessToken()).GET().build();

        final HttpResponse<String> response = send(request);

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.body()).contains("\"email\":\"owner-auth@example.test\"");
        assertThat(response.body()).contains(signup.user().id().toString());
    }

    @Test
    void me_whenAuthCookieIsMissingOrInvalid_returnsUnauthorized() {
        final HttpResponse<String> missingCookieResponse = send(
                HttpRequest.newBuilder().uri(apiUri("/v1/auth/me")).GET().build()
        );
        final HttpResponse<String> invalidCookieResponse = send(
                HttpRequest.newBuilder().uri(apiUri("/v1/auth/me"))
                        .header("Cookie", "ITAM_AUTH=not-a-valid-token").GET().build()
        );

        assertThat(missingCookieResponse.statusCode()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(invalidCookieResponse.statusCode()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    }

    @Test
    void signOut_clearsAuthCookie() {
        final TenantSignupResponse signup = signupTenantAdmin();
        final String cookie = cookieHeaderValue(firstHeader(signInOverHttp(signup), "Set-Cookie"));
        final HttpRequest request = HttpRequest.newBuilder().uri(apiUri("/v1/auth/sign-out"))
                .header("Cookie", cookie).POST(HttpRequest.BodyPublishers.noBody()).build();

        final HttpResponse<String> response = send(request);
        final String setCookie = firstHeader(response, "Set-Cookie");

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(setCookie).contains("ITAM_AUTH=");
        assertThat(setCookie).contains("Max-Age=0");
        assertThat(setCookie).contains("Path=/");
        assertThat(setCookie).contains("SameSite=Lax");
        assertThat(setCookie).contains("HttpOnly");
    }

    @Test
    void corsPreflight_allowsConfiguredOriginAndCredentials() {
        final HttpRequest request = HttpRequest.newBuilder().uri(apiUri("/v1/auth/me"))
                .header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "GET")
                .header(
                        "Access-Control-Request-Headers",
                        "Authorization, Content-Type, X-Tenant-Id"
                ).method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();

        final HttpResponse<String> response = send(request);

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(firstHeader(response, "Access-Control-Allow-Origin"))
                .isEqualTo("http://localhost:3000");
        assertThat(firstHeader(response, "Access-Control-Allow-Credentials")).isEqualTo("true");
        assertThat(values(response, "Access-Control-Allow-Methods")).contains("GET");
        assertThat(values(response, "Access-Control-Allow-Headers")).contains("Authorization");
        assertThat(values(response, "Access-Control-Allow-Headers")).contains("Content-Type");
        assertThat(values(response, "Access-Control-Allow-Headers")).contains("X-Tenant-Id");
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

    private HttpResponse<String> signInOverHttp(final TenantSignupResponse signup) {
        final HttpRequest request = HttpRequest.newBuilder().uri(apiUri("/v1/auth/sign-in"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(signInBody(signup))).build();
        return send(request);
    }

    private String signInBody(final TenantSignupResponse signup) {
        return """
                {
                  "subdomain": "%s",
                  "email": "owner-auth@example.test",
                  "password": "correct-horse-battery-staple"
                }
                """.formatted(signup.tenant().subdomain());
    }

    private URI apiUri(final String path) {
        return URI.create("http://localhost:" + port + "/api" + path);
    }

    private String firstHeader(final HttpResponse<String> response, final String headerName) {
        return response.headers().firstValue(headerName)
                .orElseThrow(() -> new AssertionError("Missing header: " + headerName));
    }

    private String cookieHeaderValue(final String setCookie) {
        return setCookie.substring(0, setCookie.indexOf(';'));
    }

    private List<String> values(final HttpResponse<String> response, final String headerName) {
        return response.headers().allValues(headerName).stream()
                .flatMap(value -> List.of(value.split(",\\s*")).stream()).toList();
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
