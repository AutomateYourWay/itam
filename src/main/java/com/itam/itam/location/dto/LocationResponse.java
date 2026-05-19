package com.itam.itam.location.dto;

import com.itam.itam.location.Location;
import java.time.Instant;
import java.util.UUID;

/** Response payload returned for tenant-scoped location operations. */
public record LocationResponse(
        UUID id, UUID tenantId, String name, String address, String city, String zip,
        String country, UUID parentLocationId, Instant createdAt, Instant updatedAt
) {

    public static LocationResponse from(Location location) {
        return new LocationResponse(
                location.getId(),
                location.getTenantId(),
                location.getName(),
                location.getAddress(),
                location.getCity(),
                location.getZip(),
                location.getCountry(),
                location.getParentLocationId(),
                location.getCreatedAt(),
                location.getUpdatedAt()
        );
    }
}
