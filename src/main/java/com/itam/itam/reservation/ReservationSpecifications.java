package com.itam.itam.reservation;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Composable reservation filters for tenant-scoped search use cases. */
final class ReservationSpecifications {

    private ReservationSpecifications() {
    }

    static Specification<Reservation> hasAssetId(UUID assetId) {
        return (root, query, builder) -> builder.equal(root.get("asset").get("id"), assetId);
    }

    static Specification<Reservation> hasUserId(UUID userId) {
        return (root, query, builder) -> builder.equal(root.get("userId"), userId);
    }

    static Specification<Reservation> hasLocationId(UUID locationId) {
        return (root, query, builder) -> builder.equal(root.get("locationId"), locationId);
    }

    static Specification<Reservation> hasStatus(ReservationStatus status) {
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    static Specification<Reservation> overlapsWindow(Instant dateFrom, Instant dateTo) {
        return (root, query, builder) -> builder.and(
                builder.lessThan(root.get("dateFrom"), dateTo),
                builder.greaterThan(root.get("dateTo"), dateFrom)
        );
    }

    static Specification<Reservation> endsAfterOrAt(Instant dateFrom) {
        return (root, query, builder) -> builder.greaterThanOrEqualTo(root.get("dateTo"), dateFrom);
    }

    static Specification<Reservation> startsBeforeOrAt(Instant dateTo) {
        return (root, query, builder) -> builder.lessThanOrEqualTo(root.get("dateFrom"), dateTo);
    }
}
