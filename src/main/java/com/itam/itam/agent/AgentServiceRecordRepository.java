package com.itam.itam.agent;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentServiceRecordRepository extends JpaRepository<AgentServiceRecord, UUID> {

    void deleteByTenantIdAndDeviceId(UUID tenantId, UUID deviceId);
}
