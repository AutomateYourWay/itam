package com.itam.itam.user.dto;

import com.itam.itam.user.User;
import com.itam.itam.user.UserRole;
import com.itam.itam.user.UserStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Response payload returned for user operations; password hashes are
 * intentionally omitted.
 */
public record UserResponse(
        UUID id, UUID tenantId, String firstName, String lastName, String identificationNumber,
        String email, UserRole role, String location, String phoneNumber, String city, String state,
        String zipcode, String country, UserStatus status, String department, UUID teamId,
        UUID managerId, String timeZone, LocalDate offboardingDate, String description,
        Instant createdAt, Instant updatedAt
) {

    /** Maps a user entity into its public API response shape. */
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getTenantId(),
                user.getFirstName(),
                user.getLastName(),
                user.getIdentificationNumber(),
                user.getEmail(),
                user.getRole(),
                user.getLocation(),
                user.getPhoneNumber(),
                user.getCity(),
                user.getState(),
                user.getZipcode(),
                user.getCountry(),
                user.getStatus(),
                user.getDepartment(),
                user.getTeamId(),
                user.getManagerId(),
                user.getTimeZone(),
                user.getOffboardingDate(),
                user.getDescription(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
