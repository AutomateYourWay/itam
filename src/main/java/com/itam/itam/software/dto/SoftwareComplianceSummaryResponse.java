package com.itam.itam.software.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Fleet-level SAM compliance summary for the current tenant. */
public record SoftwareComplianceSummaryResponse(
        @JsonProperty("product_count") int productCount,
        @JsonProperty("compliant_count") long compliantCount,
        @JsonProperty("under_licensed_count") long underLicensedCount,
        @JsonProperty("over_licensed_count") long overLicensedCount,
        @JsonProperty("unlicensed_count") long unlicensedCount,
        @JsonProperty("expiring_soon_count") long expiringSoonCount,
        List<SoftwareCatalogItemResponse> products
) {}
