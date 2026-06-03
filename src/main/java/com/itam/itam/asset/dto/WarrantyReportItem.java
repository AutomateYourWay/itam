package com.itam.itam.asset.dto;

import com.itam.itam.asset.Asset;
import com.itam.itam.asset.WarrantyStatus;
import java.time.LocalDate;
import java.util.UUID;

/** Warranty report row for a hardware asset. */
public record WarrantyReportItem(
        UUID assetId, String assetName, LocalDate warrantyStartDate, LocalDate warrantyEndDate,
        WarrantyStatus warrantyStatus, Long daysRemaining, UUID vendorId
) {

    public static WarrantyReportItem from(Asset asset, LocalDate today) {
        Long daysRemaining = asset.getWarrantyEndDate() == null
                ? null
                : java.time.temporal.ChronoUnit.DAYS.between(today, asset.getWarrantyEndDate());
        return new WarrantyReportItem(
                asset.getId(),
                asset.getName(),
                asset.getWarrantyStartDate(),
                asset.getWarrantyEndDate(),
                asset.getWarrantyStatus(),
                daysRemaining,
                asset.getVendorId()
        );
    }
}
