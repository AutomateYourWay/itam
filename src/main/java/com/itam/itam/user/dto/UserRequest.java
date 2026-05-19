package com.itam.itam.user.dto;

import com.itam.itam.user.UserRole;
import com.itam.itam.user.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/** Request payload for creating or updating a tenant-scoped user. */
public record UserRequest(
        @NotBlank @Size(max = 100) String firstName, @NotBlank @Size(max = 100) String lastName,
        @Size(max = 120) String identificationNumber,
        @NotBlank @Email @Size(max = 180) String email, @NotNull UserRole role,
        @Size(max = 160) String location, @Size(max = 60) String phoneNumber,
        @NotBlank @Size(max = 255) String password, @Size(max = 120) String city,
        @Size(max = 120) String state, @Size(max = 30) String zipcode,
        @Size(max = 120) String country, @NotNull UserStatus status,
        @Size(max = 120) String department, UUID teamId, UUID managerId,
        @Size(max = 80) String timeZone, LocalDate offboardingDate,
        @Size(max = 2000) String description
) {}
