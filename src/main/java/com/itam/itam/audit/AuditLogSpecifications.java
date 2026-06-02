package com.itam.itam.audit;

import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Dynamic filters for tenant audit log search. */
final class AuditLogSpecifications {

    private AuditLogSpecifications() {
    }

    static Specification<AuditLog> from(final AuditLogFilter filter) {
        Specification<AuditLog> specification = Specification.unrestricted();
        if (filter.userId() != null) {
            specification = specification.and(
                    (root, query, builder) -> builder.equal(root.get("userId"), filter.userId())
            );
        }
        if (filter.resourceType() != null) {
            specification = specification.and(
                    (root, query, builder) -> builder
                            .equal(root.get("resourceType"), filter.resourceType())
            );
        }
        if (filter.action() != null) {
            specification = specification.and(
                    (root, query, builder) -> builder.equal(root.get("action"), filter.action())
            );
        }
        if (filter.assetId() != null) {
            specification = specification.and(resource(AuditResourceType.ASSET, filter.assetId()));
        }
        if (filter.startDate() != null) {
            specification = specification.and(
                    (root, query, builder) -> builder
                            .greaterThanOrEqualTo(root.get("createdAt"), filter.startDate())
            );
        }
        if (filter.endDate() != null) {
            specification = specification.and(
                    (root, query, builder) -> builder
                            .lessThanOrEqualTo(root.get("createdAt"), filter.endDate())
            );
        }
        return specification;
    }

    static Specification<AuditLog> resource(
            final AuditResourceType resourceType,
            final UUID resourceId
    ) {
        return (root, query, builder) -> builder.and(
                builder.equal(root.get("resourceType"), resourceType),
                builder.equal(root.get("resourceId"), resourceId)
        );
    }
}
