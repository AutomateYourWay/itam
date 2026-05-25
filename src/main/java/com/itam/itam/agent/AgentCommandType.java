package com.itam.itam.agent;

import com.itam.itam.common.error.BadRequestException;

/** Command types currently supported by the Rust device agent. */
public enum AgentCommandType {
    COLLECT_INVENTORY("collect_inventory"), REFRESH_POLICY("refresh_policy"), RESTART_SERVICE(
            "restart_service"), SHOW_MESSAGE("show_message"), REQUEST_DIAGNOSTICS(
                    "request_diagnostics"), RUN_SCRIPT("run_script");

    private final String wireName;

    AgentCommandType(String wireName) {
        this.wireName = wireName;
    }

    public String wireName() {
        return wireName;
    }

    public static AgentCommandType fromWireName(String wireName) {
        for (AgentCommandType type : values()) {
            if (type.wireName.equals(wireName)) {
                return type;
            }
        }
        throw new BadRequestException("Unsupported agent command type: " + wireName);
    }
}
