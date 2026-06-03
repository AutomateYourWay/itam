package com.itam.itam.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** MFA verification or disable request. */
public record MfaCodeRequest(@NotBlank String code) {}
