package com.itam.itam.software;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SoftwareLicenseEntitlementRepository
        extends
            JpaRepository<SoftwareLicenseEntitlement, UUID> {

    List<SoftwareLicenseEntitlement> findAllByTenantIdOrderByCreatedAtDesc(final UUID tenantId);

    List<SoftwareLicenseEntitlement> findAllByTenantIdAndProductId(
            final UUID tenantId,
            final UUID productId
    );

    Optional<SoftwareLicenseEntitlement> findByTenantIdAndId(final UUID tenantId, final UUID id);

    @Query("""
            select e.productId as productId, coalesce(sum(e.quantity), 0) as quantity
            from SoftwareLicenseEntitlement e
            where e.tenantId = :tenantId
              and (e.startsOn is null or e.startsOn <= :asOfDate)
              and (e.expiresOn is null or e.expiresOn >= :asOfDate)
            group by e.productId
            """)
    List<SoftwareEntitlementQuantity> summarizeActiveQuantityByTenantId(
            @Param("tenantId") final UUID tenantId,
            @Param("asOfDate") final LocalDate asOfDate
    );

    interface SoftwareEntitlementQuantity {

        UUID getProductId();

        Long getQuantity();
    }
}
