package com.itam.itam.location.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Request payload for creating or updating a tenant-scoped location. */
public record LocationRequest(
        @NotBlank @Size(max = 180) String name, @Size(max = 240) String address,
        @Size(max = 120) String city, @Size(max = 30) String zip, @Size(max = 120) String country,
        UUID parentLocationId
) {}
