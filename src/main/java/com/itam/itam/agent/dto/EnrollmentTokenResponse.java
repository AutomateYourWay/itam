package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentEnrollmentToken;
import java.time.Instant;
import java.util.UUID;

/** Enrollment token metadata; rawToken is only populated at creation. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EnrollmentTokenResponse(
        UUID id, @JsonProperty("tenant_id") UUID tenantId,
        @JsonProperty("raw_token") String rawToken, @JsonProperty("expires_at") Instant expiresAt,
        @JsonProperty("max_uses") int maxUses, @JsonProperty("used_count") int usedCount,
        String labels, @JsonProperty("created_by") UUID createdBy,
        @JsonProperty("revoked_at") Instant revokedAt, @JsonProperty("created_at") Instant createdAt
) {

    public static EnrollmentTokenResponse from(AgentEnrollmentToken token, String rawToken) {
        return new EnrollmentTokenResponse(
                token.getId(),
                token.getTenantId(),
                rawToken,
                token.getExpiresAt(),
                token.getMaxUses(),
                token.getUsedCount(),
                token.getLabels(),
                token.getCreatedBy(),
                token.getRevokedAt(),
                token.getCreatedAt()
        );
    }
}
