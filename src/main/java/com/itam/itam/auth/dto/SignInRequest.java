package com.itam.itam.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Credentials submitted by the React client to obtain an access token. */
public record SignInRequest(
        @NotNull(message = "Tenant id is required") UUID tenantId,

        @Email(message = "Email must be valid") @NotBlank(message = "Email is required") String email,

        @NotBlank(message = "Password is required") String password
) {}
