package com.itam.itam.agent;

import com.itam.itam.agent.dto.AdminCreateCommandRequest;
import com.itam.itam.agent.dto.AgentCommandEnvelope;
import com.itam.itam.agent.dto.AgentCommandResultDto;
import com.itam.itam.agent.dto.AgentCommandsResponse;
import com.itam.itam.agent.dto.AgentDeviceResponse;
import com.itam.itam.agent.dto.AgentEnrollRequest;
import com.itam.itam.agent.dto.AgentEnrollResponse;
import com.itam.itam.agent.dto.AgentHeartbeatRequest;
import com.itam.itam.agent.dto.AgentInventoryRequest;
import com.itam.itam.agent.dto.AgentLogEntryResponse;
import com.itam.itam.agent.dto.AgentLogsRequest;
import com.itam.itam.agent.dto.AgentPolicyDto;
import com.itam.itam.agent.dto.CommandPayloadDto;
import com.itam.itam.agent.dto.DeviceReadinessResponse;
import com.itam.itam.agent.dto.DeviceTimelineItemResponse;
import com.itam.itam.agent.dto.EnrollmentEventResponse;
import com.itam.itam.agent.dto.EnrollmentTokenCreateRequest;
import com.itam.itam.agent.dto.EnrollmentTokenResponse;
import com.itam.itam.agent.dto.InventorySnapshotResponse;
import com.itam.itam.agent.dto.PatchStatusResponse;
import com.itam.itam.agent.dto.SoftwareInstallationResponse;
import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import com.itam.itam.vendor.Vendor;
import com.itam.itam.vendor.VendorRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Application service for endpoint-agent enrollment, inventory, policy, and
 * commands.
 */
@Service
@Transactional(readOnly = true)
public class AgentService {

    private final AgentEnrollmentTokenRepository enrollmentTokenRepository;
    private final AgentDeviceRepository deviceRepository;
    private final AgentTokenRepository agentTokenRepository;
    private final AgentHeartbeatRepository heartbeatRepository;
    private final InventorySnapshotRepository snapshotRepository;
    private final AgentHardwareDiskRepository diskRepository;
    private final AgentNetworkInterfaceRepository networkRepository;
    private final SoftwareInstallationRepository softwareRepository;
    private final AgentLocalUserRepository localUserRepository;
    private final AgentServiceRecordRepository serviceRecordRepository;
    private final AgentSecurityPostureRepository securityPostureRepository;
    private final AgentPatchStatusRepository patchStatusRepository;
    private final AgentPolicyRepository policyRepository;
    private final AgentCommandRepository commandRepository;
    private final AgentCommandResultRepository commandResultRepository;
    private final AgentLogRepository logRepository;
    private final AgentAuditEventRepository auditEventRepository;
    private final AuditLogService auditLogService;
    private final AssetRepository assetRepository;
    private final TenantRepository tenantRepository;
    private final VendorRepository vendorRepository;
    private final AgentTokenService tokenService;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public AgentService(
            AgentEnrollmentTokenRepository enrollmentTokenRepository,
            AgentDeviceRepository deviceRepository,
            AgentTokenRepository agentTokenRepository,
            AgentHeartbeatRepository heartbeatRepository,
            InventorySnapshotRepository snapshotRepository,
            AgentHardwareDiskRepository diskRepository,
            AgentNetworkInterfaceRepository networkRepository,
            SoftwareInstallationRepository softwareRepository,
            AgentLocalUserRepository localUserRepository,
            AgentServiceRecordRepository serviceRecordRepository,
            AgentSecurityPostureRepository securityPostureRepository,
            AgentPatchStatusRepository patchStatusRepository,
            AgentPolicyRepository policyRepository,
            AgentCommandRepository commandRepository,
            AgentCommandResultRepository commandResultRepository,
            AgentLogRepository logRepository,
            AgentAuditEventRepository auditEventRepository,
            AuditLogService auditLogService,
            AssetRepository assetRepository,
            TenantRepository tenantRepository,
            VendorRepository vendorRepository,
            AgentTokenService tokenService,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.enrollmentTokenRepository = enrollmentTokenRepository;
        this.deviceRepository = deviceRepository;
        this.agentTokenRepository = agentTokenRepository;
        this.heartbeatRepository = heartbeatRepository;
        this.snapshotRepository = snapshotRepository;
        this.diskRepository = diskRepository;
        this.networkRepository = networkRepository;
        this.softwareRepository = softwareRepository;
        this.localUserRepository = localUserRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.securityPostureRepository = securityPostureRepository;
        this.patchStatusRepository = patchStatusRepository;
        this.policyRepository = policyRepository;
        this.commandRepository = commandRepository;
        this.commandResultRepository = commandResultRepository;
        this.logRepository = logRepository;
        this.auditEventRepository = auditEventRepository;
        this.auditLogService = auditLogService;
        this.assetRepository = assetRepository;
        this.tenantRepository = tenantRepository;
        this.vendorRepository = vendorRepository;
        this.tokenService = tokenService;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional
    public EnrollmentTokenResponse createEnrollmentToken(
            EnrollmentTokenCreateRequest request,
            AuthenticatedUser user
    ) {
        UUID tenantId = TenantContext.requireTenantId();
        Instant now = Instant.now(clock);
        Instant expiresAt = request.expiresAt() == null
                ? now.plus(24, ChronoUnit.HOURS)
                : request.expiresAt();
        if (!expiresAt.isAfter(now)) {
            throw new BadRequestException("expires_at must be in the future");
        }
        String rawToken = tokenService.generateToken();
        AgentEnrollmentToken token = new AgentEnrollmentToken(
                tenantId,
                tokenService.hash(rawToken),
                expiresAt,
                request.maxUses() == null ? 1 : request.maxUses(),
                request.labels(),
                user.userId()
        );
        enrollmentTokenRepository.save(token);
        audit(tenantId, null, user.userId(), "enrollment_token.created", "{}");
        auditLogService.log(
                AuditAction.GENERATE_TOKEN,
                AuditResourceType.ENROLLMENT_TOKEN,
                token.getId(),
                token.getLabels(),
                null,
                EnrollmentTokenResponse.from(token, null)
        );
        return EnrollmentTokenResponse.from(token, rawToken);
    }

    public List<EnrollmentTokenResponse> listEnrollmentTokens() {
        UUID tenantId = TenantContext.requireTenantId();
        return enrollmentTokenRepository.findAllByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(token -> EnrollmentTokenResponse.from(token, null)).toList();
    }

    @Transactional
    public EnrollmentTokenResponse revokeEnrollmentToken(
            final UUID tokenId,
            final AuthenticatedUser user
    ) {
        final UUID tenantId = TenantContext.requireTenantId();
        final AgentEnrollmentToken token = enrollmentTokenRepository.findById(tokenId).filter(
                item -> tenantId.equals(item.getTenantId())
        ).orElseThrow(
                () -> new ResourceNotFoundException("Enrollment token not found: " + tokenId)
        );
        token.revoke(Instant.now(clock));
        audit(tenantId, null, user.userId(), "enrollment_token.revoked", "{}");
        return EnrollmentTokenResponse.from(token, null);
    }

    public List<EnrollmentEventResponse> listEnrollmentEvents() {
        final UUID tenantId = TenantContext.requireTenantId();
        return auditEventRepository.findTop100ByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .filter(
                        event -> event.getEventType().startsWith("agent.")
                                || event.getEventType().startsWith("enrollment_token.")
                ).map(EnrollmentEventResponse::from).toList();
    }

    @Transactional
    public AgentEnrollResponse enroll(final AgentEnrollRequest request) {
        final Instant now = Instant.now(clock);
        final AgentEnrollmentToken enrollmentToken = enrollmentTokenRepository
                .findByTokenHash(tokenService.hash(request.enrollmentToken())).orElseThrow(
                        () -> new com.itam.itam.auth.AuthenticationFailedException(
                                "Enrollment token is expired or invalid"
                        )
                );
        final UUID tenantId = request.tenantId() == null
                ? enrollmentToken.getTenantId()
                : request.tenantId();
        final Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + tenantId));
        if (!enrollmentToken.canUse(tenantId, now)) {
            throw new com.itam.itam.auth.AuthenticationFailedException(
                    "Enrollment token is expired or invalid"
            );
        }

        final String rawAgentToken = tokenService.generateToken();
        final AgentDevice device;
        final AgentPolicyDto policy;

        TenantContext.setTenant(tenant);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

            @Override
            public void afterCompletion(final int status) {
                TenantContext.clear();
            }
        });

        device = deviceRepository.save(new AgentDevice(tenantId, request.agentVersion(), now));
        agentTokenRepository
                .save(new AgentToken(tenantId, device.getId(), tokenService.hash(rawAgentToken)));
        enrollmentToken.markUsed();

        final Asset asset = new Asset("Endpoint " + device.getId(), AssetStatus.AVAILABLE);
        asset.linkAgentDevice(device.getId(), now);
        final Asset savedAsset = assetRepository.save(asset);
        device.attachAsset(savedAsset.getId());
        auditLogService.logAgent(
                tenantId,
                AuditAction.CREATE,
                AuditResourceType.AGENT_DEVICE,
                device.getId(),
                savedAsset.getName(),
                null,
                AgentDeviceResponse.from(device)
        );
        audit(tenantId, device.getId(), null, "agent.enrolled", "{}");
        policy = effectivePolicy(tenantId, device.getId());

        return new AgentEnrollResponse(device.getId(), rawAgentToken, tenantId, policy);
    }

    @Transactional
    public void heartbeat(UUID deviceId, AgentHeartbeatRequest request, AgentPrincipal principal) {
        AgentDevice device = requireAgentDevice(principal.tenantId(), deviceId);
        ensureBodyDeviceMatches(deviceId, request.deviceId());
        Instant collectedAt = request.collectedAt() == null
                ? Instant.now(clock)
                : request.collectedAt();
        device.recordHeartbeat(
                request.agentVersion(),
                request.status(),
                request.privacyMode(),
                request.queuedEvents(),
                collectedAt
        );
        heartbeatRepository.save(
                new AgentHeartbeat(
                        principal.tenantId(),
                        deviceId,
                        request.agentVersion(),
                        request.status(),
                        request.privacyMode(),
                        request.queuedEvents(),
                        collectedAt
                )
        );
        assetRepository.findByAgentDeviceId(deviceId)
                .ifPresent(asset -> asset.updateAgentLastSeenAt(collectedAt));
    }

    @Transactional
    public void inventory(UUID deviceId, AgentInventoryRequest request, AgentPrincipal principal) {
        AgentDevice device = requireAgentDevice(principal.tenantId(), deviceId);
        if (request.device() != null) {
            ensureBodyDeviceMatches(deviceId, request.device().deviceId());
        }
        Instant collectedAt = request.collectedAt() == null
                ? Instant.now(clock)
                : request.collectedAt();
        String rawJson = writeJson(request);
        InventorySnapshot snapshot = snapshotRepository.saveAndFlush(
                new InventorySnapshot(
                        principal.tenantId(),
                        deviceId,
                        request.agent() == null ? null : request.agent().name(),
                        request.agent() == null ? null : request.agent().version(),
                        null,
                        rawJson,
                        collectedAt
                )
        );
        clearLatestNormalized(principal.tenantId(), deviceId);
        saveNormalizedInventory(principal.tenantId(), deviceId, snapshot.getId(), request);
        savePatchStatus(principal.tenantId(), deviceId, snapshot.getId(), request, collectedAt);

        AgentInventoryRequest.InventoryDevice inventoryDevice = request.device();
        AgentInventoryRequest.InventoryHardware hardware = request.hardware();
        AgentInventoryRequest.InventorySecurity security = request.security();
        String diskEncryptionStatus = postureStatus(
                security == null ? null : security.diskEncryption()
        );
        String firewallStatus = postureStatus(security == null ? null : security.firewall());
        device.applyInventory(
                request.agent() == null ? null : request.agent().version(),
                inventoryDevice == null ? null : inventoryDevice.hostname(),
                inventoryDevice == null || inventoryDevice.os() == null
                        ? null
                        : inventoryDevice.os().name(),
                inventoryDevice == null || inventoryDevice.os() == null
                        ? null
                        : inventoryDevice.os().version(),
                inventoryDevice == null ? null : inventoryDevice.arch(),
                hardware == null ? null : hardware.model(),
                hardware == null ? null : hardware.manufacturer(),
                hardware == null ? null : hardware.serialNumber(),
                diskEncryptionStatus,
                firewallStatus,
                collectedAt
        );
        assetRepository.findByAgentDeviceId(deviceId).ifPresent(
                asset -> asset.updateAgentDiscovery(
                        device.getHostname(),
                        device.getOsName(),
                        device.getOsVersion(),
                        device.getArch(),
                        device.getModel(),
                        device.getManufacturer(),
                        hardware == null ? null : hardware.serialNumber(),
                        diskEncryptionStatus,
                        firewallStatus,
                        collectedAt
                )
        );
        assetRepository.findByAgentDeviceId(deviceId).ifPresent(
                asset -> resolveVendor(principal.tenantId(), device.getManufacturer())
                        .ifPresent(vendor -> asset.updateVendor(vendor.getId()))
        );
    }

    public AgentPolicyDto getAgentPolicy(UUID deviceId, AgentPrincipal principal) {
        requireAgentDevice(principal.tenantId(), deviceId);
        return effectivePolicy(principal.tenantId(), deviceId);
    }

    public AgentPolicyDto getTenantPolicy() {
        UUID tenantId = TenantContext.requireTenantId();
        return policyRepository.findByTenantIdAndDeviceIdIsNull(tenantId).map(AgentPolicyDto::from)
                .orElseGet(() -> AgentPolicyDefaults.INSTANCE.toDto());
    }

    @Transactional
    public AgentPolicyDto updateTenantPolicy(AgentPolicyDto request) {
        UUID tenantId = TenantContext.requireTenantId();
        AgentPolicy policy = policyRepository.findByTenantIdAndDeviceIdIsNull(tenantId)
                .orElseGet(() -> new AgentPolicy(tenantId, null, AgentPolicyDefaults.INSTANCE));
        final AgentPolicyDto oldValues = AgentPolicyDto.from(policy);
        policy.update(request);
        final AgentPolicyDto response = AgentPolicyDto.from(policyRepository.save(policy));
        auditLogService.log(
                AuditAction.POLICY_CHANGE,
                AuditResourceType.POLICY,
                null,
                "Tenant agent policy",
                oldValues,
                response
        );
        return response;
    }

    public AgentPolicyDto getDevicePolicy(UUID deviceId) {
        UUID tenantId = TenantContext.requireTenantId();
        requireAdminDevice(tenantId, deviceId);
        return effectivePolicy(tenantId, deviceId);
    }

    @Transactional
    public AgentPolicyDto updateDevicePolicy(UUID deviceId, AgentPolicyDto request) {
        UUID tenantId = TenantContext.requireTenantId();
        requireAdminDevice(tenantId, deviceId);
        AgentPolicy policy = policyRepository.findByTenantIdAndDeviceId(tenantId, deviceId)
                .orElseGet(() -> new AgentPolicy(tenantId, deviceId, AgentPolicyDefaults.INSTANCE));
        final AgentPolicyDto oldValues = AgentPolicyDto.from(policy);
        policy.update(request);
        final AgentPolicyDto response = AgentPolicyDto.from(policyRepository.save(policy));
        auditLogService.log(
                AuditAction.POLICY_CHANGE,
                AuditResourceType.POLICY,
                deviceId,
                "Device agent policy",
                oldValues,
                response
        );
        return response;
    }

    @Transactional
    public AgentCommandsResponse pollCommands(
            UUID deviceId,
            UUID cursor,
            AgentPrincipal principal
    ) {
        requireAgentDevice(principal.tenantId(), deviceId);
        Instant cursorCreatedAt = cursor == null
                ? null
                : commandRepository
                        .findByTenantIdAndDeviceIdAndId(principal.tenantId(), deviceId, cursor)
                        .map(AgentCommand::getCreatedAt).orElse(null);
        List<AgentCommand> commands = commandRepository
                .findAllByTenantIdAndDeviceIdAndStatusInOrderByCreatedAtAsc(
                        principal.tenantId(),
                        deviceId,
                        List.of(AgentCommandStatus.PENDING, AgentCommandStatus.DELIVERED)
                ).stream()
                .filter(
                        command -> cursorCreatedAt == null
                                || command.getCreatedAt().isAfter(cursorCreatedAt)
                ).toList();
        Instant now = Instant.now(clock);
        commands.forEach(command -> command.markDelivered(now));
        return new AgentCommandsResponse(
                commands.stream()
                        .map(
                                command -> AgentCommandEnvelope
                                        .from(command, readCommandPayload(command), null)
                        ).toList()
        );
    }

    @Transactional
    public void uploadCommandResult(
            UUID deviceId,
            UUID commandId,
            AgentCommandResultDto request,
            AgentPrincipal principal
    ) {
        AgentCommand command = requireCommand(principal.tenantId(), deviceId, commandId);
        AgentPolicyDto policy = effectivePolicy(principal.tenantId(), deviceId);
        AgentCommandResult result = new AgentCommandResult(
                principal.tenantId(),
                commandId,
                deviceId,
                request.success(),
                request.exitCode(),
                truncate(request.stdout(), policy.maxCommandOutputBytes()),
                truncate(request.stderr(), policy.maxCommandOutputBytes()),
                request.message()
        );
        commandResultRepository.save(result);
        command.markFinished(request.success(), Instant.now(clock));
    }

    @Transactional
    public void uploadLogs(UUID deviceId, AgentLogsRequest request, AgentPrincipal principal) {
        requireAgentDevice(principal.tenantId(), deviceId);
        List<AgentLogEntry> entries = request.logs().stream()
                .map(
                        log -> new AgentLogEntry(
                                principal.tenantId(),
                                deviceId,
                                log.level().toUpperCase(java.util.Locale.ROOT),
                                truncate(log.message(), 4000),
                                truncate(log.context(), 8000),
                                log.occurredAt()
                        )
                ).toList();
        logRepository.saveAll(entries);
    }

    public List<AgentLogEntryResponse> listLogs(UUID deviceId) {
        UUID tenantId = TenantContext.requireTenantId();
        requireAdminDevice(tenantId, deviceId);
        return logRepository
                .findTop100ByTenantIdAndDeviceIdOrderByOccurredAtDesc(tenantId, deviceId).stream()
                .map(AgentLogEntryResponse::from).toList();
    }

    @Transactional
    public AgentCommandEnvelope createCommand(
            UUID deviceId,
            AdminCreateCommandRequest request,
            AuthenticatedUser user
    ) {
        UUID tenantId = TenantContext.requireTenantId();
        requireAdminDevice(tenantId, deviceId);
        validateCommandPayload(request.command(), effectivePolicy(tenantId, deviceId));
        AgentCommand command = commandRepository.save(
                new AgentCommand(
                        tenantId,
                        deviceId,
                        AgentCommandType.fromWireName(request.command().type()),
                        writeJson(request.command()),
                        user.userId()
                )
        );
        audit(tenantId, deviceId, user.userId(), "command.created", command.getPayloadJson());
        auditLogService.log(
                AuditAction.RUN_COMMAND,
                AuditResourceType.AGENT_DEVICE,
                deviceId,
                request.command().type(),
                null,
                request.command()
        );
        return AgentCommandEnvelope.from(command, request.command(), null);
    }

    public List<AgentCommandEnvelope> listCommands(UUID deviceId) {
        UUID tenantId = TenantContext.requireTenantId();
        requireAdminDevice(tenantId, deviceId);
        return commandRepository.findAllByTenantIdAndDeviceIdOrderByCreatedAtAsc(tenantId, deviceId)
                .stream()
                .map(
                        command -> AgentCommandEnvelope.from(
                                command,
                                readCommandPayload(command),
                                commandResultRepository
                                        .findByTenantIdAndCommandId(tenantId, command.getId())
                                        .map(AgentCommandResultDto::from).orElse(null)
                        )
                ).toList();
    }

    public List<AgentDeviceResponse> listDevices() {
        UUID tenantId = TenantContext.requireTenantId();
        return deviceRepository.findAllByTenantIdOrderByLastSeenAtDesc(tenantId).stream()
                .map(AgentDeviceResponse::from).toList();
    }

    public AgentDeviceResponse getDevice(UUID deviceId) {
        return AgentDeviceResponse
                .from(requireAdminDevice(TenantContext.requireTenantId(), deviceId));
    }

    public DeviceReadinessResponse getDeviceReadiness(final UUID deviceId) {
        final UUID tenantId = TenantContext.requireTenantId();
        return DeviceReadinessResponse
                .from(requireAdminDevice(tenantId, deviceId), Instant.now(clock));
    }

    public List<DeviceTimelineItemResponse> listDeviceTimeline(final UUID deviceId) {
        final UUID tenantId = TenantContext.requireTenantId();
        requireAdminDevice(tenantId, deviceId);
        return auditEventRepository
                .findTop100ByTenantIdAndDeviceIdOrderByCreatedAtDesc(tenantId, deviceId).stream()
                .map(DeviceTimelineItemResponse::from).toList();
    }

    public InventorySnapshotResponse latestInventory(UUID deviceId) {
        UUID tenantId = TenantContext.requireTenantId();
        requireAdminDevice(tenantId, deviceId);
        return snapshotRepository
                .findFirstByTenantIdAndDeviceIdOrderByCollectedAtDesc(tenantId, deviceId)
                .map(InventorySnapshotResponse::from).orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Inventory snapshot not found for device: " + deviceId
                        )
                );
    }

    public List<SoftwareInstallationResponse> listSoftware(UUID deviceId) {
        UUID tenantId = TenantContext.requireTenantId();
        requireAdminDevice(tenantId, deviceId);
        return softwareRepository.findAllByTenantIdAndDeviceIdOrderByNameAsc(tenantId, deviceId)
                .stream().map(SoftwareInstallationResponse::from).toList();
    }

    public List<PatchStatusResponse> listPatchStatus() {
        return patchStatusRepository.findAllByOrderByLastUpdatedDesc().stream()
                .map(PatchStatusResponse::from).toList();
    }

    private AgentPolicyDto effectivePolicy(UUID tenantId, UUID deviceId) {
        return policyRepository.findByTenantIdAndDeviceId(tenantId, deviceId)
                .or(() -> policyRepository.findByTenantIdAndDeviceIdIsNull(tenantId))
                .map(AgentPolicyDto::from).orElseGet(() -> AgentPolicyDefaults.INSTANCE.toDto());
    }

    private AgentDevice requireAgentDevice(UUID tenantId, UUID deviceId) {
        return deviceRepository.findByTenantIdAndId(tenantId, deviceId).orElseThrow(
                () -> new ResourceNotFoundException("Agent device not found: " + deviceId)
        );
    }

    private AgentDevice requireAdminDevice(UUID tenantId, UUID deviceId) {
        return requireAgentDevice(tenantId, deviceId);
    }

    private AgentDevice requireAssetDevice(UUID tenantId, UUID assetId) {
        assetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + assetId));
        return deviceRepository.findByTenantIdAndAssetId(tenantId, assetId).orElseThrow(
                () -> new ConflictException("Asset is not linked to an enrolled agent")
        );
    }

    public AgentDeviceResponse getAssetDevice(UUID assetId) {
        return AgentDeviceResponse
                .from(requireAssetDevice(TenantContext.requireTenantId(), assetId));
    }

    public InventorySnapshotResponse latestInventoryForAsset(UUID assetId) {
        final UUID tenantId = TenantContext.requireTenantId();
        final AgentDevice device = requireAssetDevice(tenantId, assetId);
        return latestInventory(device.getId());
    }

    public List<SoftwareInstallationResponse> listSoftwareForAsset(UUID assetId) {
        final UUID tenantId = TenantContext.requireTenantId();
        final AgentDevice device = requireAssetDevice(tenantId, assetId);
        return listSoftware(device.getId());
    }

    public AgentPolicyDto getAssetPolicy(UUID assetId) {
        final UUID tenantId = TenantContext.requireTenantId();
        final AgentDevice device = requireAssetDevice(tenantId, assetId);
        return effectivePolicy(tenantId, device.getId());
    }

    @Transactional
    public AgentPolicyDto updateAssetPolicy(UUID assetId, AgentPolicyDto request) {
        final UUID tenantId = TenantContext.requireTenantId();
        final AgentDevice device = requireAssetDevice(tenantId, assetId);
        return updateDevicePolicy(device.getId(), request);
    }

    @Transactional
    public AgentCommandEnvelope createAssetCommand(
            UUID assetId,
            AdminCreateCommandRequest request,
            AuthenticatedUser user
    ) {
        final UUID tenantId = TenantContext.requireTenantId();
        final AgentDevice device = requireAssetDevice(tenantId, assetId);
        return createCommand(device.getId(), request, user);
    }

    public List<AgentCommandEnvelope> listAssetCommands(UUID assetId) {
        final UUID tenantId = TenantContext.requireTenantId();
        final AgentDevice device = requireAssetDevice(tenantId, assetId);
        return listCommands(device.getId());
    }

    private AgentCommand requireCommand(UUID tenantId, UUID deviceId, UUID commandId) {
        return commandRepository.findByTenantIdAndDeviceIdAndId(tenantId, deviceId, commandId)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Agent command not found: " + commandId)
                );
    }

    private void ensureBodyDeviceMatches(UUID pathDeviceId, UUID bodyDeviceId) {
        if (bodyDeviceId != null && !pathDeviceId.equals(bodyDeviceId)) {
            throw new ConflictException("Request device_id does not match path device id");
        }
    }

    private void validateCommandPayload(CommandPayloadDto command, AgentPolicyDto policy) {
        AgentCommandType type = AgentCommandType.fromWireName(command.type());
        if (type == AgentCommandType.SHOW_MESSAGE
                && (blank(command.title()) || blank(command.body()))) {
            throw new BadRequestException("show_message requires title and body");
        }
        if (type == AgentCommandType.RUN_SCRIPT) {
            if (!policy.allowScripts()) {
                throw new ConflictException("run_script is disabled by effective agent policy");
            }
            if (blank(command.shell()) || blank(command.script())) {
                throw new BadRequestException("run_script requires shell and script");
            }
        }
    }

    private void saveNormalizedInventory(
            UUID tenantId,
            UUID deviceId,
            UUID snapshotId,
            AgentInventoryRequest request
    ) {
        if (request.hardware() != null) {
            safe(request.hardware().disks()).forEach(
                    disk -> diskRepository.save(
                            new AgentHardwareDisk(
                                    tenantId,
                                    deviceId,
                                    snapshotId,
                                    disk.name(),
                                    disk.sizeBytes()
                            )
                    )
            );
        }
        safe(request.network()).forEach(
                network -> networkRepository.save(
                        new AgentNetworkInterface(
                                tenantId,
                                deviceId,
                                snapshotId,
                                network.name(),
                                network.macAddress(),
                                writeJson(safe(network.ipAddresses()))
                        )
                )
        );
        safe(request.software()).stream().filter(software -> !blank(software.name())).forEach(
                software -> softwareRepository.save(
                        new SoftwareInstallation(
                                tenantId,
                                deviceId,
                                snapshotId,
                                software.name(),
                                software.version(),
                                software.source(),
                                software.lastUsedAt()
                        )
                )
        );
        safe(request.users()).forEach(
                user -> localUserRepository.save(
                        new AgentLocalUser(
                                tenantId,
                                deviceId,
                                snapshotId,
                                user.username(),
                                user.isAdmin()
                        )
                )
        );
        safe(request.services()).forEach(
                service -> serviceRecordRepository.save(
                        new AgentServiceRecord(
                                tenantId,
                                deviceId,
                                snapshotId,
                                service.name(),
                                service.status()
                        )
                )
        );
        AgentInventoryRequest.InventorySecurity security = request.security();
        if (security != null) {
            securityPostureRepository.save(
                    new AgentSecurityPosture(
                            tenantId,
                            deviceId,
                            snapshotId,
                            postureStatus(security.diskEncryption()),
                            postureDetail(security.diskEncryption()),
                            postureStatus(security.firewall()),
                            postureDetail(security.firewall()),
                            postureStatus(security.screenLock()),
                            postureDetail(security.screenLock()),
                            postureStatus(security.osUpdates()),
                            postureDetail(security.osUpdates()),
                            security.adminUserCount(),
                            writeJson(safe(security.riskHints()))
                    )
            );
        }
    }

    private void savePatchStatus(
            UUID tenantId,
            UUID deviceId,
            UUID snapshotId,
            AgentInventoryRequest request,
            Instant collectedAt
    ) {
        AgentInventoryRequest.PatchStatus patch = request.patchStatus();
        String osUpdatesStatus = request.security() == null
                ? null
                : postureStatus(request.security().osUpdates());
        Integer availableUpdates = patch == null
                ? null
                : patch.availableUpdates() == null
                        ? patch.availableUpdatesCount()
                        : patch.availableUpdates();
        String complianceStatus = complianceStatus(osUpdatesStatus, availableUpdates);
        AgentPatchStatus status = patchStatusRepository.findByDeviceId(deviceId)
                .orElseGet(() -> new AgentPatchStatus(tenantId, deviceId));
        status.update(
                snapshotId,
                patch == null || patch.osVersion() == null
                        ? request.device() == null || request.device().os() == null
                                ? null
                                : request.device().os().version()
                        : patch.osVersion(),
                patch == null ? null : patch.buildNumber(),
                patch == null ? null : patch.securityPatchVersion(),
                patch == null ? null : patch.lastOsUpdateDate(),
                availableUpdates,
                complianceStatus,
                patch == null || patch.lastUpdated() == null ? collectedAt : patch.lastUpdated()
        );
        patchStatusRepository.save(status);
    }

    private String complianceStatus(String osUpdatesStatus, Integer availableUpdates) {
        if (availableUpdates != null && availableUpdates > 0) {
            return "UPDATES_AVAILABLE";
        }
        if ("enabled".equalsIgnoreCase(osUpdatesStatus)
                || "up_to_date".equalsIgnoreCase(osUpdatesStatus)) {
            return "UP_TO_DATE";
        }
        if ("not_enabled".equalsIgnoreCase(osUpdatesStatus)
                || "outdated".equalsIgnoreCase(osUpdatesStatus)) {
            return "OUTDATED";
        }
        return "UNKNOWN";
    }

    private java.util.Optional<Vendor> resolveVendor(
            final UUID tenantId,
            final String manufacturer
    ) {
        if (manufacturer == null || manufacturer.isBlank()) {
            return java.util.Optional.empty();
        }
        return vendorRepository.findByTenantIdAndNameIgnoreCase(tenantId, manufacturer).or(
                () -> java.util.Optional
                        .of(vendorRepository.save(new Vendor(tenantId, manufacturer.trim())))
        );
    }

    private void clearLatestNormalized(UUID tenantId, UUID deviceId) {
        diskRepository.deleteByTenantIdAndDeviceId(tenantId, deviceId);
        networkRepository.deleteByTenantIdAndDeviceId(tenantId, deviceId);
        softwareRepository.deleteByTenantIdAndDeviceId(tenantId, deviceId);
        localUserRepository.deleteByTenantIdAndDeviceId(tenantId, deviceId);
        serviceRecordRepository.deleteByTenantIdAndDeviceId(tenantId, deviceId);
        securityPostureRepository.deleteByTenantIdAndDeviceId(tenantId, deviceId);
    }

    private CommandPayloadDto readCommandPayload(AgentCommand command) {
        try {
            return objectMapper.readValue(command.getPayloadJson(), CommandPayloadDto.class);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Stored command payload is invalid", ex);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Unable to write JSON", ex);
        }
    }

    private void audit(
            UUID tenantId,
            UUID deviceId,
            UUID actorUserId,
            String eventType,
            String detailJson
    ) {
        auditEventRepository
                .save(new AgentAuditEvent(tenantId, deviceId, actorUserId, eventType, detailJson));
    }

    private String postureStatus(AgentInventoryRequest.PostureSignal signal) {
        return signal == null ? null : signal.status();
    }

    private String postureDetail(AgentInventoryRequest.PostureSignal signal) {
        return signal == null ? null : signal.detail();
    }

    private String truncate(String value, int maxBytes) {
        if (value == null || value.length() <= maxBytes) {
            return value;
        }
        return value.substring(0, maxBytes);
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private <T> Collection<T> safe(Collection<T> value) {
        return value == null ? List.of() : value;
    }
}
