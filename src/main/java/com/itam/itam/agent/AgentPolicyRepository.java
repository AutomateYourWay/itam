package com.itam.itam.agent;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentPolicyRepository extends JpaRepository<AgentPolicy, UUID> {

    Optional<AgentPolicy> findByTenantIdAndDeviceIdIsNull(UUID tenantId);

    Optional<AgentPolicy> findByTenantIdAndDeviceId(UUID tenantId, UUID deviceId);
}
