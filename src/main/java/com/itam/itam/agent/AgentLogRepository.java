package com.itam.itam.agent;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentLogRepository extends JpaRepository<AgentLogEntry, UUID> {

    List<AgentLogEntry> findTop100ByTenantIdAndDeviceIdOrderByOccurredAtDesc(
            UUID tenantId,
            UUID deviceId
    );
}
