package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentPolicy;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import java.util.Arrays;
import java.util.List;

/** Effective policy returned to endpoint agents. */
public record AgentPolicyDto(
        @JsonProperty("heartbeat_interval_seconds") @Min(30) int heartbeatIntervalSeconds,
        @JsonProperty("inventory_interval_seconds") @Min(60) int inventoryIntervalSeconds,
        @JsonProperty("allow_scripts") boolean allowScripts,
        @JsonProperty("script_timeout_seconds") @Min(1) int scriptTimeoutSeconds,
        @JsonProperty("max_command_output_bytes") @Min(1) int maxCommandOutputBytes,
        @JsonProperty("enabled_collectors") @NotEmpty List<String> enabledCollectors,
        @JsonProperty("privacy_mode_override") String privacyModeOverride
) {

    public static AgentPolicyDto from(AgentPolicy policy) {
        return new AgentPolicyDto(
                policy.getHeartbeatIntervalSeconds(),
                policy.getInventoryIntervalSeconds(),
                policy.isAllowScripts(),
                policy.getScriptTimeoutSeconds(),
                policy.getMaxCommandOutputBytes(),
                Arrays.stream(policy.getEnabledCollectors().split(","))
                        .filter(value -> !value.isBlank()).toList(),
                policy.getPrivacyModeOverride()
        );
    }
}
