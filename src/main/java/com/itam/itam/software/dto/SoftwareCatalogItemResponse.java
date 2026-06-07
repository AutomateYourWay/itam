package com.itam.itam.software.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.software.SoftwareComplianceStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Catalog row with discovery, entitlement, and compliance rollups. */
public record SoftwareCatalogItemResponse(
        @JsonProperty("product_id") UUID productId, String publisher,
        @JsonProperty("product_name") String productName, String edition,
        @JsonProperty("discovered_installs") long discoveredInstalls,
        @JsonProperty("installed_devices") long installedDevices,
        @JsonProperty("entitled_quantity") long entitledQuantity,
        @JsonProperty("entitlement_count") int entitlementCount, SoftwareComplianceStatus status,
        @JsonProperty("expiring_soon") boolean expiringSoon,
        @JsonProperty("next_expiry_on") LocalDate nextExpiryOn,
        @JsonProperty("last_discovered_at") Instant lastDiscoveredAt,
        @JsonProperty("last_used_at") Instant lastUsedAt
) {}
