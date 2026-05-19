package com.itam.itam.reservation;

import com.itam.itam.asset.Asset;
import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/** Tenant-scoped reservation window for a single asset. */
@Entity
@Table(name = "reservations")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class Reservation extends TenantScopedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private UUID locationId;

    @Column(nullable = false)
    private Instant dateFrom;

    @Column(nullable = false)
    private Instant dateTo;

    @Column(length = 2000)
    private String comments;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status = ReservationStatus.RESERVED;

    protected Reservation() {
    }

    public Reservation(
            Asset asset,
            UUID userId,
            UUID locationId,
            Instant dateFrom,
            Instant dateTo,
            String comments
    ) {
        this.asset = asset;
        this.userId = userId;
        this.locationId = locationId;
        this.dateFrom = dateFrom;
        this.dateTo = dateTo;
        this.comments = comments;
    }

    public Reservation(
            UUID tenantId,
            Asset asset,
            UUID userId,
            UUID locationId,
            Instant dateFrom,
            Instant dateTo,
            String comments
    ) {
        this(asset, userId, locationId, dateFrom, dateTo, comments);
        assignTenant(tenantId);
    }

    public Asset getAsset() {
        return asset;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getLocationId() {
        return locationId;
    }

    public Instant getDateFrom() {
        return dateFrom;
    }

    public Instant getDateTo() {
        return dateTo;
    }

    public String getComments() {
        return comments;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public boolean isReserved() {
        return status == ReservationStatus.RESERVED;
    }

    public void fulfill() {
        status = ReservationStatus.FULFILLED;
    }

    public void cancel() {
        status = ReservationStatus.CANCELLED;
    }

    public void expire() {
        status = ReservationStatus.EXPIRED;
    }
}
