package com.itam.itam.reservation.dto;

import java.time.Instant;
import java.util.UUID;

/** Optional filters for tenant-scoped reservation search. */
public record ReservationFilter(
        UUID assetId, UUID userId, UUID locationId, Instant dateFrom, Instant dateTo
) {}
