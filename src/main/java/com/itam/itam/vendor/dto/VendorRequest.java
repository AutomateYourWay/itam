package com.itam.itam.vendor.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request payload for tenant vendor management. */
public record VendorRequest(
        @NotBlank @Size(max = 180) String name, @Size(max = 200) String website,
        @Email @Size(max = 180) String contactEmail, @Size(max = 60) String contactPhone
) {}
