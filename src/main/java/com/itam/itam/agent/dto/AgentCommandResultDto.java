package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.agent.AgentCommandResult;

/** Command result uploaded by the endpoint agent. */
public record AgentCommandResultDto(
        boolean success, @JsonProperty("exit_code") Integer exitCode, String stdout, String stderr,
        String message
) {

    public static AgentCommandResultDto from(AgentCommandResult result) {
        if (result == null) {
            return null;
        }
        return new AgentCommandResultDto(
                result.isSuccess(),
                result.getExitCode(),
                result.getStdout(),
                result.getStderr(),
                result.getMessage()
        );
    }
}
