package com.itam.itam.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Credentials submitted by the React client to obtain an access token. */
public record SignInRequest(
        @NotBlank(message = "Subdomain is required") @Size(max = 80) @Pattern(regexp = "^[a-z0-9][a-z0-9-]*[a-z0-9]$") String subdomain,

        @Email(message = "Email must be valid") @NotBlank(message = "Email is required") String email,

        @NotBlank(message = "Password is required") String password,

        @Size(max = 16) String mfaCode
) {

    public SignInRequest(String subdomain, String email, String password) {
        this(subdomain, email, password, null);
    }
}
