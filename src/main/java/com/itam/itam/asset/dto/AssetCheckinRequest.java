package com.itam.itam.asset.dto;

import com.itam.itam.asset.CheckoutCondition;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** Request payload for checking an asset back in. */
@Schema(description = "Checks a checked-out asset back in.")
public record AssetCheckinRequest(
    @Schema(
            description =
                "Location where the asset was returned. Defaults to the current asset location.")
        UUID returnLocationId,
    @Schema(description = "Return condition. Defaults to GOOD.") CheckoutCondition condition,
    @Schema(description = "Required when condition is DAMAGED.") String notes,
    @Schema(description = "Actor performing the check-in. Reserved for future audit logging.")
        UUID performedById) {}
