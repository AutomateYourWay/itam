package com.itam.itam.agent;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventorySnapshotRepository extends JpaRepository<InventorySnapshot, UUID> {

    Optional<InventorySnapshot> findFirstByTenantIdAndDeviceIdOrderByCollectedAtDesc(
            UUID tenantId,
            UUID deviceId
    );
}
