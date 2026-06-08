package com.itam.itam.software.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public record SoftwareSavingsSummaryResponse(
        @JsonProperty("potential_savings") BigDecimal potentialSavings,
        @JsonProperty("unused_installs") long unusedInstalls,
        @JsonProperty("over_licensed_products") long overLicensedProducts,
        @JsonProperty("open_tasks") long openTasks,
        @JsonProperty("verified_savings") BigDecimal verifiedSavings, String currency
) {}
