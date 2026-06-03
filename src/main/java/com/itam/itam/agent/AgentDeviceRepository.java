package com.itam.itam.agent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentDeviceRepository extends JpaRepository<AgentDevice, UUID> {

    List<AgentDevice> findAllByTenantIdOrderByLastSeenAtDesc(UUID tenantId);

    List<AgentDevice> findAllByOrderByLastSeenAtDesc();

    Optional<AgentDevice> findByTenantIdAndId(UUID tenantId, UUID id);

    Optional<AgentDevice> findByTenantIdAndAssetId(UUID tenantId, UUID assetId);

    List<AgentDevice> findAllByTenantIdAndAssetIdIn(UUID tenantId, List<UUID> assetIds);
}
