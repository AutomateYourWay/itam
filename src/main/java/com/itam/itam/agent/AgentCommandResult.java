package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Result uploaded by an endpoint after executing a command. */
@Entity
@Table(name = "agent_command_results")
public class AgentCommandResult extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID commandId;

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private boolean success;

    private Integer exitCode;

    @Column(columnDefinition = "TEXT")
    private String stdout;

    @Column(columnDefinition = "TEXT")
    private String stderr;

    @Column(columnDefinition = "TEXT")
    private String message;

    protected AgentCommandResult() {
    }

    public AgentCommandResult(
            UUID tenantId,
            UUID commandId,
            UUID deviceId,
            boolean success,
            Integer exitCode,
            String stdout,
            String stderr,
            String message
    ) {
        assignTenant(tenantId);
        this.commandId = commandId;
        this.deviceId = deviceId;
        this.success = success;
        this.exitCode = exitCode;
        this.stdout = stdout;
        this.stderr = stderr;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public Integer getExitCode() {
        return exitCode;
    }

    public String getStdout() {
        return stdout;
    }

    public String getStderr() {
        return stderr;
    }

    public String getMessage() {
        return message;
    }
}
