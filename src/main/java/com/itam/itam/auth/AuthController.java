package com.itam.itam.auth;

import com.itam.itam.auth.dto.SignInRequest;
import com.itam.itam.auth.dto.SignInResponse;
import com.itam.itam.common.response.ApiResponse;
import com.itam.itam.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for stateless user authentication from browser clients. */
@RestController
@RequestMapping("/v1/auth")
@Tag(name = "Authentication", description = "Sign in, sign out, and current user session endpoints.")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieService authCookieService;
    private final JwtService jwtService;

    public AuthController(
            final AuthService authService,
            final AuthCookieService authCookieService,
            final JwtService jwtService
    ) {
        this.authService = authService;
        this.authCookieService = authCookieService;
        this.jwtService = jwtService;
    }

    /** Authenticates credentials and returns a short-lived JWT bearer token. */
    @PostMapping("/sign-in")
    @Operation(summary = "Sign in")
    public ApiResponse<SignInResponse> signIn(
            @Valid @RequestBody final SignInRequest request,
            final HttpServletResponse response
    ) {
        final AuthSession authSession = authService.signInSession(request);
        writeSessionCookies(response, authSession);
        return ApiResponse.success(authSession.response());
    }

    /** Renews the short-lived bearer token from the httpOnly refresh cookie. */
    @PostMapping("/refresh")
    @Operation(summary = "Refresh session")
    public ApiResponse<SignInResponse> refresh(
            final HttpServletRequest request,
            final HttpServletResponse response
    ) {
        final String refreshToken = authCookieService.readRefreshToken(request)
                .orElseThrow(() -> new AuthenticationFailedException("Refresh session is missing"));
        final AuthSession authSession = authService
                .refreshSession(jwtService.parseRefreshToken(refreshToken));
        writeSessionCookies(response, authSession);
        return ApiResponse.success(authSession.response());
    }

    /** Clears the browser auth cookie and confirms sign-out. */
    @PostMapping("/sign-out")
    @Operation(summary = "Sign out")
    public ApiResponse<Void> signOut(final HttpServletResponse response) {
        authCookieService.clearAuthCookie(response);
        return ApiResponse.success(null);
    }

    /** Returns the public profile for the authenticated token or cookie. */
    @GetMapping("/me")
    @Operation(summary = "Current user")
    public ApiResponse<UserResponse> me(
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        return ApiResponse.success(authService.currentUser(authenticatedUser));
    }

    private void writeSessionCookies(
            final HttpServletResponse response,
            final AuthSession authSession
    ) {
        authCookieService.addAuthCookie(response, authSession.response().accessToken());
        authCookieService.addRefreshCookie(response, authSession.refreshToken());
    }
}
