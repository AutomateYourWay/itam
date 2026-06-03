package com.itam.itam.auth;

import com.itam.itam.auth.dto.MfaCodeRequest;
import com.itam.itam.auth.dto.MfaSetupResponse;
import com.itam.itam.auth.dto.MfaVerifyResponse;
import com.itam.itam.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for authenticator-app MFA management. */
@RestController
@RequestMapping("/v1/mfa")
public class MfaController {

    private final MfaService mfaService;

    public MfaController(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @PostMapping("/setup")
    public ApiResponse<MfaSetupResponse> setup(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser
    ) {
        return ApiResponse.success(mfaService.setup(authenticatedUser));
    }

    @PostMapping("/verify")
    public ApiResponse<MfaVerifyResponse> verify(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody MfaCodeRequest request
    ) {
        return ApiResponse.success(mfaService.verify(authenticatedUser, request));
    }

    @PostMapping("/disable")
    public ApiResponse<MfaVerifyResponse> disable(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody MfaCodeRequest request
    ) {
        return ApiResponse.success(mfaService.disable(authenticatedUser, request));
    }
}
