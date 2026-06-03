package com.itam.itam.agent.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** Batch of operational logs uploaded by the endpoint agent. */
public record AgentLogsRequest(@Valid @NotEmpty List<AgentLogEntryRequest> logs) {}
