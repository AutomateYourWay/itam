package com.itam.itam.agent;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentCommandResultRepository extends JpaRepository<AgentCommandResult, UUID> {

    Optional<AgentCommandResult> findByTenantIdAndCommandId(UUID tenantId, UUID commandId);
}
