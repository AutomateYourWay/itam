package com.itam.itam.asset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** Request payload for checking an asset out to a user for a time window. */
@Schema(description = "Checks out an available asset. Checkout starts at the current server time.")
public record AssetCheckoutRequest(
    @Schema(description = "User receiving the asset.", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        UUID checkedOutToId,
    @Schema(
            description = "Checkout or pickup location.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        UUID locationId,
    @Schema(
            description = "Required return timestamp. Must be after today's UTC date.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        Instant checkoutUntil,
    @Schema(
            description =
                "Actor performing the checkout. Required only for checkout-on-behalf validation; not persisted until audit logs exist.")
        UUID performedById,
    @Schema(
            description =
                "Reservation being fulfilled. The reservation must be RESERVED and current.")
        UUID reservationId,
    @Schema(description = "Ignored. Checkout start is always the current server time.")
        Instant checkoutFrom) {}
