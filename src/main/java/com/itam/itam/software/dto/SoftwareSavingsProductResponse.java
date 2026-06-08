package com.itam.itam.software.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SoftwareSavingsProductResponse(
        @JsonProperty("product_id") UUID productId,
        @JsonProperty("product_name") String productName, String publisher,
        @JsonProperty("installed_devices") long installedDevices,
        @JsonProperty("active_licenses") long activeLicenses,
        @JsonProperty("unused_installs") long unusedInstalls,
        @JsonProperty("unit_cost") BigDecimal unitCost,
        @JsonProperty("renewal_date") LocalDate renewalDate,
        @JsonProperty("potential_savings") BigDecimal potentialSavings, String currency,
        @JsonProperty("compliance_status") String complianceStatus,
        @JsonProperty("recommended_action") String recommendedAction
) {

    public static SoftwareSavingsProductResponse from(final SoftwareCatalogItemResponse item) {
        return new SoftwareSavingsProductResponse(
                item.productId(),
                item.productName(),
                item.publisher(),
                item.installedDevices(),
                item.entitledQuantity(),
                0L,
                item.unitCostAmount(),
                item.nextExpiryOn(),
                item.potentialSavingsAmount(),
                item.costCurrency(),
                item.status().name(),
                item.recommendedAction()
        );
    }
}
