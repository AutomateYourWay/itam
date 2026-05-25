package com.itam.itam.agent;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentLocalUserRepository extends JpaRepository<AgentLocalUser, UUID> {

    void deleteByTenantIdAndDeviceId(UUID tenantId, UUID deviceId);
}
