package com.itam.itam.asset;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Persistence access for tenant-scoped assets. */
public interface AssetRepository extends JpaRepository<Asset, UUID> {

    /**
     * Lists assets in the current tenant scope. Tenant filtering is applied by
     * Hibernate.
     */
    List<Asset> findAllByOrderByNameAsc();

    /** Lists assets currently checked out to a user in the current tenant scope. */
    List<Asset> findAllByCheckedOutToIdOrderByNameAsc(UUID checkedOutToId);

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

    /** Streams assets in the current tenant scope for CSV export. */
    @Query("select a from Asset a order by a.name asc")
    java.util.stream.Stream<Asset> streamAllByOrderByNameAsc();

    /** Returns lower-cased AIN values already present in the current tenant. */
    @Query("select lower(a.ain) from Asset a where a.ain is not null and lower(a.ain) in :ains")
    List<String> findExistingLowerAins(Collection<String> ains);

    /** Finds the asset linked to a discovered endpoint agent device. */
    java.util.Optional<Asset> findByAgentDeviceId(UUID agentDeviceId);
}
