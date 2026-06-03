package com.itam.itam.agent;

import com.itam.itam.agent.dto.AgentCommandResultDto;
import com.itam.itam.agent.dto.AgentCommandsResponse;
import com.itam.itam.agent.dto.AgentEnrollRequest;
import com.itam.itam.agent.dto.AgentEnrollResponse;
import com.itam.itam.agent.dto.AgentHeartbeatRequest;
import com.itam.itam.agent.dto.AgentInventoryRequest;
import com.itam.itam.agent.dto.AgentLogsRequest;
import com.itam.itam.agent.dto.AgentPolicyDto;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Agent-facing contract consumed by the Rust device-agent. */
@RestController
@RequestMapping("/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/enroll")
    public AgentEnrollResponse enroll(@Valid @RequestBody AgentEnrollRequest request) {
        return agentService.enroll(request);
    }

    @PostMapping("/{deviceId}/heartbeat")
    public ResponseEntity<Void> heartbeat(
            @PathVariable UUID deviceId,
            @Valid @RequestBody AgentHeartbeatRequest request,
            @AuthenticationPrincipal AgentPrincipal principal
    ) {
        agentService.heartbeat(deviceId, request, principal);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{deviceId}/inventory")
    public ResponseEntity<Void> inventory(
            @PathVariable UUID deviceId,
            @RequestBody AgentInventoryRequest request,
            @AuthenticationPrincipal AgentPrincipal principal
    ) {
        agentService.inventory(deviceId, request, principal);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{deviceId}/policy")
    public AgentPolicyDto policy(
            @PathVariable UUID deviceId,
            @AuthenticationPrincipal AgentPrincipal principal
    ) {
        return agentService.getAgentPolicy(deviceId, principal);
    }

    @GetMapping("/{deviceId}/commands")
    public AgentCommandsResponse commands(
            @PathVariable UUID deviceId,
            @RequestParam(required = false) UUID cursor,
            @AuthenticationPrincipal AgentPrincipal principal
    ) {
        return agentService.pollCommands(deviceId, cursor, principal);
    }

    @PostMapping("/{deviceId}/commands/{commandId}/result")
    public ResponseEntity<Void> commandResult(
            @PathVariable UUID deviceId,
            @PathVariable UUID commandId,
            @RequestBody AgentCommandResultDto request,
            @AuthenticationPrincipal AgentPrincipal principal
    ) {
        agentService.uploadCommandResult(deviceId, commandId, request, principal);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{deviceId}/logs")
    public ResponseEntity<Void> logs(
            @PathVariable UUID deviceId,
            @Valid @RequestBody AgentLogsRequest request,
            @AuthenticationPrincipal AgentPrincipal principal
    ) {
        agentService.uploadLogs(deviceId, request, principal);
        return ResponseEntity.noContent().build();
    }
}
