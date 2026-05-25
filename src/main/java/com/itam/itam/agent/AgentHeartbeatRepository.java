package com.itam.itam.agent;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentHeartbeatRepository extends JpaRepository<AgentHeartbeat, UUID> {}
