package com.itam.itam.auth;

import com.itam.itam.auth.dto.SignInRequest;
import com.itam.itam.auth.dto.SignInResponse;
import com.itam.itam.common.response.ApiResponse;
import com.itam.itam.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

    public AuthController(final AuthService authService) {
        this.authService = authService;
    }

    /** Authenticates credentials and returns a short-lived JWT bearer token. */
    @PostMapping("/sign-in")
    @Operation(summary = "Sign in")
    public ApiResponse<SignInResponse> signIn(@Valid @RequestBody final SignInRequest request) {
        return ApiResponse.success(authService.signIn(request));
    }

    /** Confirms sign-out for stateless clients after they discard their token. */
    @PostMapping("/sign-out")
    @Operation(summary = "Sign out")
    public ApiResponse<Void> signOut() {
        return ApiResponse.success(null);
    }

    /** Returns the public profile for the authenticated bearer token. */
    @GetMapping("/me")
    @Operation(summary = "Current user")
    public ApiResponse<UserResponse> me(
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        return ApiResponse.success(authService.currentUser(authenticatedUser));
    }
}
