package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.SoftwareInstallation;
import java.time.Instant;
import java.util.UUID;

/** Admin-facing software discovery row. */
public record SoftwareInstallationResponse(
        @JsonProperty("device_id") UUID deviceId, String name, String version, String source,
        @JsonProperty("last_used_at") Instant lastUsedAt
) {

    public static SoftwareInstallationResponse from(SoftwareInstallation software) {
        return new SoftwareInstallationResponse(
                software.getDeviceId(),
                software.getName(),
                software.getVersion(),
                software.getSource(),
                software.getLastUsedAt()
        );
    }
}
