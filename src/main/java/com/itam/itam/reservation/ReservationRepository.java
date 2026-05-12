package com.itam.itam.reservation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Persistence access for tenant-scoped asset reservations. */
public interface ReservationRepository
    extends JpaRepository<Reservation, UUID>, JpaSpecificationExecutor<Reservation> {

  /** Lists reservations for one asset in the current tenant scope. */
  @Query(
      """
      select reservation
      from Reservation reservation
      where reservation.asset.id = :assetId
        and reservation.tenantId = ?#{@currentTenantProvider.requireTenantId()}
      order by reservation.dateFrom asc
      """)
  List<Reservation> findAllScopedByAssetId(@Param("assetId") UUID assetId);

  /** Finds a reservation for one asset by UUID in the current tenant scope. */
  @Query(
      """
      select reservation
      from Reservation reservation
      where reservation.id = :id
        and reservation.asset.id = :assetId
        and reservation.tenantId = ?#{@currentTenantProvider.requireTenantId()}
      """)
  Optional<Reservation> findScopedByAssetIdAndId(
      @Param("assetId") UUID assetId, @Param("id") UUID id);

  /** Checks whether a requested window overlaps an existing reservation for the asset. */
  @Query(
      """
      select count(reservation) > 0
      from Reservation reservation
      where reservation.asset.id = :assetId
        and reservation.tenantId = ?#{@currentTenantProvider.requireTenantId()}
        and reservation.dateFrom < :dateTo
        and reservation.dateTo > :dateFrom
      """)
  boolean existsOverlappingScopedReservation(
      @Param("assetId") UUID assetId,
      @Param("dateFrom") Instant dateFrom,
      @Param("dateTo") Instant dateTo);
}
