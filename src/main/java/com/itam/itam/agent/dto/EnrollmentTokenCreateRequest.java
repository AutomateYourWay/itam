package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import java.time.Instant;

/** Admin request to create an agent enrollment token. */
public record EnrollmentTokenCreateRequest(
        @JsonProperty("expires_at") Instant expiresAt,
        @JsonProperty("max_uses") @Min(1) Integer maxUses, String labels
) {}
