package com.itam.itam.reservation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Read-only result for asset availability over a requested date range. */
@Schema(description = "Read-only availability check result. This query does not change state.")
public record AvailabilityResponse(
    UUID assetId,
    Instant dateFrom,
    Instant dateTo,
    @Schema(
            description =
                "True when asset lifecycle, active checkout, and RESERVED reservations allow the range.")
        boolean available,
    @Schema(
            description =
                "True when the asset is currently checked out and overlaps the requested range.")
        boolean activeCheckoutConflict,
    List<ReservationResponse> conflictingReservations) {}
