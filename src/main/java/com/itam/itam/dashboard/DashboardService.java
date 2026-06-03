package com.itam.itam.dashboard;

import com.itam.itam.agent.AgentDevice;
import com.itam.itam.agent.AgentDeviceRepository;
import com.itam.itam.agent.AgentPatchStatusRepository;
import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.audit.AuditLogRepository;
import com.itam.itam.audit.dto.AuditLogResponse;
import com.itam.itam.software.SoftwareLicenseEntitlement;
import com.itam.itam.software.SoftwareLicenseEntitlementRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Builds tenant-wide operational dashboard metrics. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final Duration OFFLINE_THRESHOLD = Duration.ofDays(3);

    private final AssetRepository assetRepository;
    private final AgentDeviceRepository agentDeviceRepository;
    private final AgentPatchStatusRepository patchStatusRepository;
    private final SoftwareLicenseEntitlementRepository entitlementRepository;
    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    public DashboardService(
            AssetRepository assetRepository,
            AgentDeviceRepository agentDeviceRepository,
            AgentPatchStatusRepository patchStatusRepository,
            SoftwareLicenseEntitlementRepository entitlementRepository,
            AuditLogRepository auditLogRepository,
            Clock clock
    ) {
        this.assetRepository = assetRepository;
        this.agentDeviceRepository = agentDeviceRepository;
        this.patchStatusRepository = patchStatusRepository;
        this.entitlementRepository = entitlementRepository;
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    public DashboardResponse get() {
        List<Asset> assets = assetRepository.findAllByOrderByNameAsc();
        List<AgentDevice> devices = agentDeviceRepository.findAllByOrderByLastSeenAtDesc();
        List<SoftwareLicenseEntitlement> entitlements = entitlementRepository.findAll();
        LocalDate today = LocalDate.now(clock);
        return new DashboardResponse(
                assetMetrics(assets),
                agentMetrics(devices),
                licenseMetrics(entitlements, today),
                warrantyMetrics(assets, today),
                auditLogRepository.findTop20ByOrderByCreatedAtDesc().stream()
                        .map(AuditLogResponse::from).toList()
        );
    }

    private Map<String, Long> assetMetrics(List<Asset> assets) {
        EnumMap<AssetStatus, Long> counts = new EnumMap<>(AssetStatus.class);
        assets.forEach(asset -> counts.merge(asset.getStatus(), 1L, Long::sum));
        return Map.of(
                "totalAssets",
                (long) assets.size(),
                "assignedAssets",
                counts.getOrDefault(AssetStatus.ASSIGNED, 0L),
                "availableAssets",
                counts.getOrDefault(AssetStatus.AVAILABLE, 0L),
                "reservedAssets",
                counts.getOrDefault(AssetStatus.RESERVED, 0L),
                "checkedOutAssets",
                counts.getOrDefault(AssetStatus.CHECKED_OUT, 0L),
                "retiredAssets",
                counts.getOrDefault(AssetStatus.RETIRED, 0L)
        );
    }

    private Map<String, Long> agentMetrics(List<AgentDevice> devices) {
        Instant now = Instant.now(clock);
        long offline = devices.stream()
                .filter(
                        device -> device.getLastSeenAt() == null
                                || device.getLastSeenAt().isBefore(now.minus(OFFLINE_THRESHOLD))
                ).count();
        long neverSeen = devices.stream().filter(device -> device.getLastSeenAt() == null).count();
        long needingUpdates = patchStatusRepository.countByComplianceStatusNot("UP_TO_DATE");
        return Map.of(
                "onlineDevices",
                (long) devices.size() - offline,
                "offlineDevices",
                offline,
                "neverSeenDevices",
                neverSeen,
                "devicesNeedingUpdates",
                needingUpdates
        );
    }

    private Map<String, Long> licenseMetrics(
            List<SoftwareLicenseEntitlement> entitlements,
            LocalDate today
    ) {
        long total = entitlements.stream().mapToLong(SoftwareLicenseEntitlement::getQuantity).sum();
        long available = entitlements.stream()
                .filter(
                        entitlement -> entitlement.getExpiresOn() == null
                                || !entitlement.getExpiresOn().isBefore(today)
                ).mapToLong(SoftwareLicenseEntitlement::getQuantity).sum();
        return Map.of(
                "totalLicenses",
                total,
                "allocatedLicenses",
                0L,
                "availableLicenses",
                available,
                "nonCompliantLicenses",
                0L
        );
    }

    private Map<String, Long> warrantyMetrics(List<Asset> assets, LocalDate today) {
        return Map.of(
                "expiredWarranties",
                assets.stream()
                        .filter(
                                asset -> asset.getWarrantyEndDate() != null
                                        && asset.getWarrantyEndDate().isBefore(today)
                        ).count(),
                "expiringIn30Days",
                expiringWithin(assets, today, 30),
                "expiringIn90Days",
                expiringWithin(assets, today, 90)
        );
    }

    private long expiringWithin(List<Asset> assets, LocalDate today, int days) {
        LocalDate end = today.plusDays(days);
        return assets.stream()
                .filter(
                        asset -> asset.getWarrantyEndDate() != null
                                && !asset.getWarrantyEndDate().isBefore(today)
                                && !asset.getWarrantyEndDate().isAfter(end)
                ).count();
    }
}
