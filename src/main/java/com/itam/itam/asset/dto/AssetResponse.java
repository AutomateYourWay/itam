package com.itam.itam.asset.dto;

import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record AssetResponse(
    UUID id,
    UUID tenantId,
    String name,
    String seqsNum,
    UUID locationId,
    UUID assignedToId,
    UUID reservationId,
    AssetStatus status,
    String ain,
    String description,
    String manufacturer,
    String biosSerialNumber,
    BigDecimal purchasePrice,
    BigDecimal salvageValue,
    LocalDate purchasedOn,
    UUID vendorId,
    Instant createdAt,
    Instant updatedAt) {

  public static AssetResponse from(Asset asset) {
    return new AssetResponse(
        asset.getId(),
        asset.getTenantId(),
        asset.getName(),
        asset.getSeqsNum(),
        asset.getLocationId(),
        asset.getAssignedToId(),
        asset.getReservationId(),
        asset.getStatus(),
        asset.getAin(),
        asset.getDescription(),
        asset.getManufacturer(),
        asset.getBiosSerialNumber(),
        asset.getPurchasePrice(),
        asset.getSalvageValue(),
        asset.getPurchasedOn(),
        asset.getVendorId(),
        asset.getCreatedAt(),
        asset.getUpdatedAt());
  }
}
