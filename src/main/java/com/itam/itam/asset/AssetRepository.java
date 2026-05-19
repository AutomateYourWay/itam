package com.itam.itam.asset;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for tenant-scoped assets. */
public interface AssetRepository extends JpaRepository<Asset, UUID> {

    /**
     * Lists assets in the current tenant scope. Tenant filtering is applied by
     * Hibernate.
     */
    List<Asset> findAllByOrderByNameAsc();

    /**
     * Checks whether an asset inventory number already exists in the current tenant
     * scope.
     */
    boolean existsByAinIgnoreCase(String ain);

    /**
     * Checks whether an asset inventory number exists on another asset in the
     * current tenant.
     */
    boolean existsByAinIgnoreCaseAndIdNot(String ain, UUID id);

    /** Lists active checkouts whose return date has passed. */
    List<Asset> findAllByStatusAndCheckoutUntilBefore(AssetStatus status, Instant now);
}
