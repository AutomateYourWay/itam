package com.itam.itam.agent;

import com.itam.itam.agent.dto.AdminCreateCommandRequest;
import com.itam.itam.agent.dto.AgentCommandEnvelope;
import com.itam.itam.agent.dto.AgentDeviceResponse;
import com.itam.itam.agent.dto.AgentLogEntryResponse;
import com.itam.itam.agent.dto.AgentPolicyDto;
import com.itam.itam.agent.dto.DeviceReadinessResponse;
import com.itam.itam.agent.dto.DeviceTimelineItemResponse;
import com.itam.itam.agent.dto.EnrollmentEventResponse;
import com.itam.itam.agent.dto.EnrollmentTokenCreateRequest;
import com.itam.itam.agent.dto.EnrollmentTokenResponse;
import com.itam.itam.agent.dto.InventorySnapshotResponse;
import com.itam.itam.agent.dto.PatchStatusResponse;
import com.itam.itam.agent.dto.SoftwareInstallationResponse;
import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.common.response.ApiResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * JWT-protected admin APIs for agent enrollment, devices, policy, and commands.
 */
@RestController
@RequestMapping("/v1")
public class AgentAdminController {

    private final AgentService agentService;

    public AgentAdminController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/agent-enrollment-tokens")
    public ResponseEntity<ApiResponse<EnrollmentTokenResponse>> createEnrollmentToken(
            @Valid @RequestBody EnrollmentTokenCreateRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        EnrollmentTokenResponse response = agentService.createEnrollmentToken(request, user);
        return ResponseEntity
                .created(URI.create("/api/v1/agent-enrollment-tokens/" + response.id()))
                .body(ApiResponse.success(response));
    }

    @GetMapping("/agent-enrollment-tokens")
    public ApiResponse<List<EnrollmentTokenResponse>> listEnrollmentTokens() {
        return ApiResponse.success(agentService.listEnrollmentTokens());
    }

    @PostMapping("/agent-enrollment-tokens/{tokenId}/revoke")
    public ApiResponse<EnrollmentTokenResponse> revokeEnrollmentToken(
            @PathVariable UUID tokenId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.success(agentService.revokeEnrollmentToken(tokenId, user));
    }

    @GetMapping("/enrollment-events")
    public ApiResponse<List<EnrollmentEventResponse>> listEnrollmentEvents() {
        return ApiResponse.success(agentService.listEnrollmentEvents());
    }

    @GetMapping("/agent-devices")
    public ApiResponse<List<AgentDeviceResponse>> listDevices() {
        return ApiResponse.success(agentService.listDevices());
    }

    @GetMapping("/agent-devices/{deviceId}")
    public ApiResponse<AgentDeviceResponse> getDevice(@PathVariable UUID deviceId) {
        return ApiResponse.success(agentService.getDevice(deviceId));
    }

    @GetMapping("/agent-devices/{deviceId}/readiness")
    public ApiResponse<DeviceReadinessResponse> getDeviceReadiness(@PathVariable UUID deviceId) {
        return ApiResponse.success(agentService.getDeviceReadiness(deviceId));
    }

    @GetMapping("/agent-devices/{deviceId}/timeline")
    public ApiResponse<List<DeviceTimelineItemResponse>> listDeviceTimeline(
            @PathVariable UUID deviceId
    ) {
        return ApiResponse.success(agentService.listDeviceTimeline(deviceId));
    }

    @GetMapping("/assets/{assetId}/agent")
    public ApiResponse<AgentDeviceResponse> getAssetAgent(@PathVariable UUID assetId) {
        return ApiResponse.success(agentService.getAssetDevice(assetId));
    }

    @GetMapping("/agent-devices/{deviceId}/inventory/latest")
    public ApiResponse<InventorySnapshotResponse> latestInventory(@PathVariable UUID deviceId) {
        return ApiResponse.success(agentService.latestInventory(deviceId));
    }

    @GetMapping("/assets/{assetId}/agent/inventory/latest")
    public ApiResponse<InventorySnapshotResponse> latestAssetInventory(@PathVariable UUID assetId) {
        return ApiResponse.success(agentService.latestInventoryForAsset(assetId));
    }

    @GetMapping("/agent-devices/{deviceId}/software")
    public ApiResponse<List<SoftwareInstallationResponse>> software(@PathVariable UUID deviceId) {
        return ApiResponse.success(agentService.listSoftware(deviceId));
    }

    @GetMapping("/patch-status")
    public ApiResponse<List<PatchStatusResponse>> patchStatus() {
        return ApiResponse.success(agentService.listPatchStatus());
    }

    @GetMapping("/assets/{assetId}/agent/software")
    public ApiResponse<List<SoftwareInstallationResponse>> assetSoftware(
            @PathVariable UUID assetId
    ) {
        return ApiResponse.success(agentService.listSoftwareForAsset(assetId));
    }

    @GetMapping("/agent-policy")
    public ApiResponse<AgentPolicyDto> getTenantPolicy() {
        return ApiResponse.success(agentService.getTenantPolicy());
    }

    @PutMapping("/agent-policy")
    public ApiResponse<AgentPolicyDto> updateTenantPolicy(
            @Valid @RequestBody AgentPolicyDto request
    ) {
        return ApiResponse.success(agentService.updateTenantPolicy(request));
    }

    @GetMapping("/agent-devices/{deviceId}/policy")
    public ApiResponse<AgentPolicyDto> getDevicePolicy(@PathVariable UUID deviceId) {
        return ApiResponse.success(agentService.getDevicePolicy(deviceId));
    }

    @GetMapping("/agent-devices/{deviceId}/effective-policy")
    public ApiResponse<AgentPolicyDto> getEffectivePolicy(@PathVariable UUID deviceId) {
        return ApiResponse.success(agentService.getDevicePolicy(deviceId));
    }

    @GetMapping("/assets/{assetId}/agent/policy")
    public ApiResponse<AgentPolicyDto> getAssetPolicy(@PathVariable UUID assetId) {
        return ApiResponse.success(agentService.getAssetPolicy(assetId));
    }

    @PutMapping("/agent-devices/{deviceId}/policy")
    public ApiResponse<AgentPolicyDto> updateDevicePolicy(
            @PathVariable UUID deviceId,
            @Valid @RequestBody AgentPolicyDto request
    ) {
        return ApiResponse.success(agentService.updateDevicePolicy(deviceId, request));
    }

    @PutMapping("/assets/{assetId}/agent/policy")
    public ApiResponse<AgentPolicyDto> updateAssetPolicy(
            @PathVariable UUID assetId,
            @Valid @RequestBody AgentPolicyDto request
    ) {
        return ApiResponse.success(agentService.updateAssetPolicy(assetId, request));
    }

    @PostMapping("/agent-devices/{deviceId}/commands")
    public ResponseEntity<ApiResponse<AgentCommandEnvelope>> createCommand(
            @PathVariable UUID deviceId,
            @Valid @RequestBody AdminCreateCommandRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        AgentCommandEnvelope response = agentService.createCommand(deviceId, request, user);
        return ResponseEntity.created(
                URI.create("/api/v1/agent-devices/" + deviceId + "/commands/" + response.id())
        ).body(ApiResponse.success(response));
    }

    @PostMapping("/assets/{assetId}/agent/commands")
    public ResponseEntity<ApiResponse<AgentCommandEnvelope>> createAssetCommand(
            @PathVariable UUID assetId,
            @Valid @RequestBody AdminCreateCommandRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        AgentCommandEnvelope response = agentService.createAssetCommand(assetId, request, user);
        return ResponseEntity.created(
                URI.create("/api/v1/assets/" + assetId + "/agent/commands/" + response.id())
        ).body(ApiResponse.success(response));
    }

    @GetMapping("/agent-devices/{deviceId}/commands")
    public ApiResponse<List<AgentCommandEnvelope>> listCommands(@PathVariable UUID deviceId) {
        return ApiResponse.success(agentService.listCommands(deviceId));
    }

    @GetMapping("/agent-devices/{deviceId}/logs")
    public ApiResponse<List<AgentLogEntryResponse>> listLogs(@PathVariable UUID deviceId) {
        return ApiResponse.success(agentService.listLogs(deviceId));
    }

    @GetMapping("/assets/{assetId}/agent/commands")
    public ApiResponse<List<AgentCommandEnvelope>> listAssetCommands(@PathVariable UUID assetId) {
        return ApiResponse.success(agentService.listAssetCommands(assetId));
    }
}
