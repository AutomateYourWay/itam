package com.itam.itam.asset.dto;

import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.asset.AssetType;
import com.itam.itam.asset.WarrantyStatus;
import com.itam.itam.tag.dto.TagResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Response payload returned for asset inventory operations. */
public record AssetResponse(
        UUID id, UUID tenantId, String name, String seqsNum, UUID locationId, UUID checkedOutToId,
        Instant checkoutFrom, Instant checkoutUntil, AssetStatus status, String ain,
        AssetType assetType, String description, String manufacturer, String biosSerialNumber,
        BigDecimal purchasePrice, BigDecimal salvageValue, LocalDate purchasedOn, UUID vendorId,
        LocalDate warrantyStartDate, LocalDate warrantyEndDate, WarrantyStatus warrantyStatus,
        List<TagResponse> tags, UUID agentDeviceId, String discoveredHostname,
        String discoveredOsName, String discoveredOsVersion, String discoveredArch,
        String hardwareModel, String diskEncryptionStatus, String firewallStatus,
        Instant agentLastSeenAt, Instant agentLastInventoryAt, Instant createdAt, Instant updatedAt
) {

    /** Maps an asset entity into its API response shape. */
    public static AssetResponse from(Asset asset) {
        return new AssetResponse(
                asset.getId(),
                asset.getTenantId(),
                asset.getName(),
                asset.getSeqsNum(),
                asset.getLocationId(),
                asset.getCheckedOutToId(),
                asset.getCheckoutFrom(),
                asset.getCheckoutUntil(),
                asset.getStatus(),
                asset.getAin(),
                asset.getAssetType(),
                asset.getDescription(),
                asset.getManufacturer(),
                asset.getBiosSerialNumber(),
                asset.getPurchasePrice(),
                asset.getSalvageValue(),
                asset.getPurchasedOn(),
                asset.getVendorId(),
                asset.getWarrantyStartDate(),
                asset.getWarrantyEndDate(),
                asset.getWarrantyStatus(),
                asset.getTags().stream().map(TagResponse::from).toList(),
                asset.getAgentDeviceId(),
                asset.getDiscoveredHostname(),
                asset.getDiscoveredOsName(),
                asset.getDiscoveredOsVersion(),
                asset.getDiscoveredArch(),
                asset.getHardwareModel(),
                asset.getDiskEncryptionStatus(),
                asset.getFirewallStatus(),
                asset.getAgentLastSeenAt(),
                asset.getAgentLastInventoryAt(),
                asset.getCreatedAt(),
                asset.getUpdatedAt()
        );
    }
}
