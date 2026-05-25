package com.itam.itam.agent;

import com.itam.itam.agent.dto.AgentPolicyDto;
import java.util.List;

/** Built-in fallback policy when no tenant or device policy exists. */
public final class AgentPolicyDefaults {

    public static final AgentPolicyDefaults INSTANCE = new AgentPolicyDefaults();

    private AgentPolicyDefaults() {
    }

    public AgentPolicyDto toDto() {
        return new AgentPolicyDto(
                300,
                1800,
                false,
                30,
                16384,
                List.of("host", "hardware", "network", "software", "security", "users", "services"),
                null
        );
    }
}
