package com.itam.itam.software.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.software.SoftwareLicenseEntitlement;
import com.itam.itam.software.SoftwareProduct;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Software license entitlement returned to admins. */
public record SoftwareLicenseEntitlementResponse(
        UUID id, @JsonProperty("product_id") UUID productId, String publisher,
        @JsonProperty("product_name") String productName, String edition,
        @JsonProperty("license_metric") String licenseMetric, Integer quantity,
        @JsonProperty("contract_number") String contractNumber,
        @JsonProperty("starts_on") LocalDate startsOn,
        @JsonProperty("expires_on") LocalDate expiresOn,
        @JsonProperty("renewal_notice_on") LocalDate renewalNoticeOn,
        @JsonProperty("cost_amount") BigDecimal costAmount,
        @JsonProperty("cost_currency") String costCurrency, String owner, String notes,
        @JsonProperty("created_at") Instant createdAt, @JsonProperty("updated_at") Instant updatedAt
) {

    public static SoftwareLicenseEntitlementResponse from(
            final SoftwareLicenseEntitlement entitlement,
            final SoftwareProduct product
    ) {
        return new SoftwareLicenseEntitlementResponse(
                entitlement.getId(),
                entitlement.getProductId(),
                product.getPublisher(),
                product.getName(),
                product.getEdition(),
                entitlement.getLicenseMetric().name(),
                entitlement.getQuantity(),
                entitlement.getContractNumber(),
                entitlement.getStartsOn(),
                entitlement.getExpiresOn(),
                entitlement.getRenewalNoticeOn(),
                entitlement.getCostAmount(),
                entitlement.getCostCurrency(),
                entitlement.getOwner(),
                entitlement.getNotes(),
                entitlement.getCreatedAt(),
                entitlement.getUpdatedAt()
        );
    }
}
