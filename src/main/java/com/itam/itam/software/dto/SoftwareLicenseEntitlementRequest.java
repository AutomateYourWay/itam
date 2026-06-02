package com.itam.itam.software.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.software.LicenseMetric;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Request to create or replace a software license entitlement. */
public record SoftwareLicenseEntitlementRequest(
        @JsonProperty("product_id") UUID productId, String publisher,
        @JsonProperty("product_name") @NotBlank String productName, String edition,
        @JsonProperty("license_metric") @NotNull LicenseMetric licenseMetric,
        @NotNull @Min(0) Integer quantity, @JsonProperty("contract_number") String contractNumber,
        @JsonProperty("starts_on") LocalDate startsOn,
        @JsonProperty("expires_on") LocalDate expiresOn,
        @JsonProperty("renewal_notice_on") LocalDate renewalNoticeOn,
        @JsonProperty("cost_amount") BigDecimal costAmount,
        @JsonProperty("cost_currency") @Size(min = 3, max = 3) String costCurrency, String owner,
        String notes
) {}
