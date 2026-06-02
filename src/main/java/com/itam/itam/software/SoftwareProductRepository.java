package com.itam.itam.software;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoftwareProductRepository extends JpaRepository<SoftwareProduct, UUID> {

    List<SoftwareProduct> findAllByTenantIdOrderByNameAsc(final UUID tenantId);

    Optional<SoftwareProduct> findByTenantIdAndId(final UUID tenantId, final UUID id);

    Optional<SoftwareProduct> findByTenantIdAndNormalizedKey(
            final UUID tenantId,
            final String normalizedKey
    );
}
