package com.itam.itam.agent;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentHardwareDiskRepository extends JpaRepository<AgentHardwareDisk, UUID> {

    void deleteByTenantIdAndDeviceId(UUID tenantId, UUID deviceId);
}
