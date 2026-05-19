package com.itam.itam.location;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for tenant-scoped locations. */
public interface LocationRepository extends JpaRepository<Location, UUID> {

    /**
     * Lists locations in the current tenant scope. Tenant filtering is applied by
     * Hibernate.
     */
    List<Location> findAllByOrderByNameAsc();
}
