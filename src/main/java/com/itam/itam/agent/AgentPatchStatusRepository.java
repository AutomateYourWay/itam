package com.itam.itam.agent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for latest endpoint patch status. */
public interface AgentPatchStatusRepository extends JpaRepository<AgentPatchStatus, UUID> {

    List<AgentPatchStatus> findAllByOrderByLastUpdatedDesc();

    Optional<AgentPatchStatus> findByDeviceId(UUID deviceId);

    long countByComplianceStatusNot(String complianceStatus);
}
