package com.itam.itam.reservation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Persistence access for tenant-scoped asset reservations. */
public interface ReservationRepository
        extends
            JpaRepository<Reservation, UUID>,
            JpaSpecificationExecutor<Reservation> {

    /** Lists reservations for one asset in the current tenant scope. */
    List<Reservation> findAllByAssetIdOrderByDateFromAsc(UUID assetId);

    /** Finds a reservation for one asset by UUID in the current tenant scope. */
    Optional<Reservation> findByAssetIdAndId(UUID assetId, UUID id);

    /**
     * Checks whether a requested window overlaps an existing reservation for the
     * asset.
     */
    boolean existsByAssetIdAndStatusAndDateFromBeforeAndDateToAfter(
            UUID assetId,
            ReservationStatus status,
            Instant dateTo,
            Instant dateFrom
    );

    List<Reservation> findAllByAssetIdAndStatusAndDateFromBeforeAndDateToAfter(
            UUID assetId,
            ReservationStatus status,
            Instant dateTo,
            Instant dateFrom
    );

    List<Reservation> findAllByStatusAndDateFromBefore(ReservationStatus status, Instant now);
}
