package com.itam.itam.reservation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Request payload for reserving an asset for a user and time window. */
@Schema(description = "Creates a RESERVED reservation without changing asset lifecycle state.")
public record ReservationRequest(
    @Schema(
            description = "User the reservation is for.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        UUID userId,
    @Schema(
            description = "Expected usage or pickup location.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        UUID locationId,
    @Schema(
            description = "Reservation start timestamp, inclusive.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        Instant dateFrom,
    @Schema(
            description = "Reservation end timestamp, exclusive.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        Instant dateTo,
    @Schema(description = "Optional notes for the reservation.", maxLength = 2000) @Size(max = 2000)
        String comments) {}
