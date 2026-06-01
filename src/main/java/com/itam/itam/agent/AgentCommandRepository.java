package com.itam.itam.agent;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentCommandRepository extends JpaRepository<AgentCommand, UUID> {

    Optional<AgentCommand> findByTenantIdAndDeviceIdAndId(UUID tenantId, UUID deviceId, UUID id);

    List<AgentCommand> findAllByTenantIdAndDeviceIdOrderByCreatedAtAsc(
            UUID tenantId,
            UUID deviceId
    );

    List<AgentCommand> findAllByTenantIdAndDeviceIdAndStatusInOrderByCreatedAtAsc(
            UUID tenantId,
            UUID deviceId,
            Collection<AgentCommandStatus> statuses
    );
}
