package com.itam.itam.reservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Request payload for reserving an asset for a user and time window. */
public record ReservationRequest(
    @NotNull UUID userId,
    @NotNull UUID locationId,
    @NotNull Instant dateFrom,
    @NotNull Instant dateTo,
    @Size(max = 2000) String comments) {}
