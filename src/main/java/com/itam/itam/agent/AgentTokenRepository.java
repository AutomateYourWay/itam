package com.itam.itam.agent;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentTokenRepository extends JpaRepository<AgentToken, UUID> {

    Optional<AgentToken> findByTokenHash(String tokenHash);

    boolean existsByTenantIdAndDeviceIdAndRevokedAtIsNull(UUID tenantId, UUID deviceId);
}
