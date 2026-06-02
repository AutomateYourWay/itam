package com.itam.itam.vendor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for tenant-scoped vendors. */
public interface VendorRepository extends JpaRepository<Vendor, UUID> {

    List<Vendor> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    Optional<Vendor> findByNameIgnoreCase(String name);

    Optional<Vendor> findByTenantIdAndNameIgnoreCase(UUID tenantId, String name);
}
