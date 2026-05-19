package com.itam.itam.tenant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Public signup payload that creates a tenant and its first admin user. */
public record TenantSignupRequest(
        @NotBlank @Size(max = 160) String companyName,
        @NotBlank @Size(max = 80) @Pattern(regexp = "^[a-z0-9][a-z0-9-]*[a-z0-9]$") String subdomain,
        @NotBlank @Email @Size(max = 180) String email, @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName, @NotBlank @Size(max = 255) String password,
        @Size(max = 60) String phone
) {}
