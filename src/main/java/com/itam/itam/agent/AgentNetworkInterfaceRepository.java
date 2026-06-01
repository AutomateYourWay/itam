package com.itam.itam.agent;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentNetworkInterfaceRepository
        extends
            JpaRepository<AgentNetworkInterface, UUID> {

    void deleteByTenantIdAndDeviceId(UUID tenantId, UUID deviceId);
}
