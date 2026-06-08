package com.itam.itam.agent;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentAuditEventRepository extends JpaRepository<AgentAuditEvent, UUID> {

    List<AgentAuditEvent> findTop100ByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    List<AgentAuditEvent> findTop100ByTenantIdAndDeviceIdOrderByCreatedAtDesc(
            UUID tenantId,
            UUID deviceId
    );
}
