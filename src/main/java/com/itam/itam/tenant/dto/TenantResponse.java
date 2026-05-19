package com.itam.itam.tenant.dto;

import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantStatus;
import java.time.Instant;
import java.util.UUID;

/** Response payload returned for tenant/company profile operations. */
public record TenantResponse(
        UUID id, String name, String subdomain, int overdueEscalationDays, String subscriptionId,
        String legalName, String registrationNumber, String email, String phoneNumber,
        String website, String city, String state, String zipcode, String country,
        TenantStatus status, String description, Instant createdAt, Instant updatedAt
) {

    /** Maps a tenant entity into its API response shape. */
    public static TenantResponse from(Tenant tenant) {
        return new TenantResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getSubdomain(),
                tenant.getOverdueEscalationDays(),
                tenant.getSubscriptionId(),
                tenant.getLegalName(),
                tenant.getRegistrationNumber(),
                tenant.getEmail(),
                tenant.getPhoneNumber(),
                tenant.getWebsite(),
                tenant.getCity(),
                tenant.getState(),
                tenant.getZipcode(),
                tenant.getCountry(),
                tenant.getStatus(),
                tenant.getDescription(),
                tenant.getCreatedAt(),
                tenant.getUpdatedAt()
        );
    }
}
