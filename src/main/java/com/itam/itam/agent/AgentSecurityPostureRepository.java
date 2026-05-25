package com.itam.itam.agent;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentSecurityPostureRepository extends JpaRepository<AgentSecurityPosture, UUID> {

    void deleteByTenantIdAndDeviceId(UUID tenantId, UUID deviceId);

    Optional<AgentSecurityPosture> findFirstByTenantIdAndDeviceIdOrderByCreatedAtDesc(
            UUID tenantId,
            UUID deviceId
    );
}
