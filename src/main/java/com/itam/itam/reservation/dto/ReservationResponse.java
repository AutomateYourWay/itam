package com.itam.itam.reservation.dto;

import com.itam.itam.reservation.Reservation;
import com.itam.itam.reservation.ReservationStatus;
import java.time.Instant;
import java.util.UUID;

/** Response payload returned for asset reservation operations. */
public record ReservationResponse(
        UUID id, UUID tenantId, UUID assetId, UUID userId, UUID locationId, Instant dateFrom,
        Instant dateTo, String comments, ReservationStatus status, Instant createdAt,
        Instant updatedAt
) {

    /** Maps a reservation entity into its API response shape. */
    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getTenantId(),
                reservation.getAsset().getId(),
                reservation.getUserId(),
                reservation.getLocationId(),
                reservation.getDateFrom(),
                reservation.getDateTo(),
                reservation.getComments(),
                reservation.getStatus(),
                reservation.getCreatedAt(),
                reservation.getUpdatedAt()
        );
    }
}
