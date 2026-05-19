package com.itam.itam.reservation;

import com.itam.itam.reservation.dto.AvailabilityResponse;
import com.itam.itam.reservation.dto.ReservationFilter;
import com.itam.itam.reservation.dto.ReservationRequest;
import com.itam.itam.reservation.dto.ReservationResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Service contract for tenant-scoped asset reservation use cases. */
public interface ReservationService {

    /** Lists reservations for an asset in the current tenant. */
    List<ReservationResponse> listForAsset(UUID assetId);

    /** Filters reservations in the current tenant. */
    List<ReservationResponse> filter(ReservationFilter filter);

    /** Returns a reservation for an asset from the current tenant by UUID. */
    ReservationResponse get(UUID assetId, UUID reservationId);

    /** Reserves an asset for a user and time window. */
    ReservationResponse reserve(UUID assetId, ReservationRequest request);

    ReservationResponse cancel(UUID assetId, UUID reservationId);

    AvailabilityResponse availability(UUID assetId, Instant dateFrom, Instant dateTo);
}
