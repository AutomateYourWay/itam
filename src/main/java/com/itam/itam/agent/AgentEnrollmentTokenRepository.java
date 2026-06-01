package com.itam.itam.agent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentEnrollmentTokenRepository extends JpaRepository<AgentEnrollmentToken, UUID> {

    Optional<AgentEnrollmentToken> findByTokenHash(String tokenHash);

    List<AgentEnrollmentToken> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);
}
