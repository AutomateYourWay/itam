package com.itam.itam.vendor.dto;

import com.itam.itam.vendor.Vendor;
import java.time.Instant;
import java.util.UUID;

/** Vendor response returned to admins. */
public record VendorResponse(
        UUID id, UUID tenantId, String name, String website, String contactEmail,
        String contactPhone, Instant createdAt, Instant updatedAt
) {

    public static VendorResponse from(final Vendor vendor) {
        return new VendorResponse(
                vendor.getId(),
                vendor.getTenantId(),
                vendor.getName(),
                vendor.getWebsite(),
                vendor.getContactEmail(),
                vendor.getContactPhone(),
                vendor.getCreatedAt(),
                vendor.getUpdatedAt()
        );
    }
}
