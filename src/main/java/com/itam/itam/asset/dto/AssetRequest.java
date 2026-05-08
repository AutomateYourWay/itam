package com.itam.itam.asset.dto;

import com.itam.itam.asset.AssetStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Request payload for creating or updating a tenant-scoped asset. */
public record AssetRequest(
    @NotBlank @Size(max = 180) String name,
    @Size(max = 120) String seqsNum,
    UUID locationId,
    UUID assignedToId,
    UUID reservationId,
    @NotNull AssetStatus status,
    @Size(max = 120) String ain,
    @Size(max = 2000) String description,
    @Size(max = 160) String manufacturer,
    @Size(max = 160) String biosSerialNumber,
    @DecimalMin("0.00") BigDecimal purchasePrice,
    @DecimalMin("0.00") BigDecimal salvageValue,
    LocalDate purchasedOn,
    UUID vendorId) {}
