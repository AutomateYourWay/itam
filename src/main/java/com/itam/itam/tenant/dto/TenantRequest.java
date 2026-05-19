package com.itam.itam.tenant.dto;

import com.itam.itam.tenant.TenantStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request payload for creating or updating a tenant/company profile. */
public record TenantRequest(
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 80) @Pattern(regexp = "^[a-z0-9][a-z0-9-]*[a-z0-9]$") String subdomain,
        @Min(0) Integer overdueEscalationDays, @Size(max = 120) String subscriptionId,
        @Size(max = 180) String legalName, @Size(max = 120) String registrationNumber,
        @Email @Size(max = 180) String email, @Size(max = 60) String phoneNumber,
        @Size(max = 200) String website, @Size(max = 120) String city,
        @Size(max = 120) String state, @Size(max = 30) String zipcode,
        @Size(max = 120) String country, @NotNull TenantStatus status,
        @Size(max = 2000) String description
) {}
