package com.itam.itam.notification;

import com.itam.itam.agent.AgentDevice;
import com.itam.itam.agent.AgentDeviceRepository;
import com.itam.itam.agent.SoftwareInstallation;
import com.itam.itam.agent.SoftwareInstallationRepository;
import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.software.SoftwareLicenseEntitlement;
import com.itam.itam.software.SoftwareLicenseEntitlementRepository;
import com.itam.itam.software.SoftwareProduct;
import com.itam.itam.software.SoftwareProductRepository;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Daily automation that turns operational thresholds into tenant notifications.
 */
@Service
public class NotificationAutomationJob {

    private static final List<Integer> OFFLINE_THRESHOLDS = List.of(3, 7, 30);
    private static final List<Integer> EXPIRATION_THRESHOLDS = List.of(90, 30, 7);
    private static final int UNUSED_SOFTWARE_THRESHOLD = 90;
    private static final String DEVICE_OFFLINE = "DEVICE_OFFLINE";
    private static final String WARRANTY_EXPIRING = "WARRANTY_EXPIRING";
    private static final String LICENSE_EXPIRING = "LICENSE_EXPIRING";
    private static final String SOFTWARE_UNUSED = "SOFTWARE_UNUSED";
    private static final String AGENT_DEVICE_RESOURCE = "AGENT_DEVICE";
    private static final String ASSET_RESOURCE = "ASSET";
    private static final String LICENSE_RESOURCE = "LICENSE";
    private static final String SOFTWARE_INSTALLATION_RESOURCE = "SOFTWARE_INSTALLATION";

    private final AgentDeviceRepository deviceRepository;
    private final AssetRepository assetRepository;
    private final SoftwareLicenseEntitlementRepository entitlementRepository;
    private final SoftwareInstallationRepository installationRepository;
    private final SoftwareProductRepository productRepository;
    private final TenantRepository tenantRepository;
    private final PersistentNotificationService notificationService;
    private final Clock clock;

    public NotificationAutomationJob(
            final AgentDeviceRepository deviceRepository,
            final AssetRepository assetRepository,
            final SoftwareLicenseEntitlementRepository entitlementRepository,
            final SoftwareInstallationRepository installationRepository,
            final SoftwareProductRepository productRepository,
            final TenantRepository tenantRepository,
            final PersistentNotificationService notificationService,
            final Clock clock
    ) {
        this.deviceRepository = deviceRepository;
        this.assetRepository = assetRepository;
        this.entitlementRepository = entitlementRepository;
        this.installationRepository = installationRepository;
        this.productRepository = productRepository;
        this.tenantRepository = tenantRepository;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Scheduled(cron = "0 30 1 * * *", zone = "UTC")
    @Transactional
    public void runDailyNotificationAutomation() {
        evaluateOperationalAlerts();
    }

    /**
     * Evaluates each tenant's offline devices, expiring warranties, and expiring
     * license entitlements.
     */
    @Transactional
    public void evaluateOperationalAlerts() {
        final Instant now = Instant.now(clock);
        final LocalDate notificationDate = LocalDate.now(clock);
        for (final Tenant tenant : tenantRepository.findAll()) {
            try {
                TenantContext.setTenant(tenant);
                createOfflineDeviceNotifications(now, notificationDate);
                createWarrantyNotifications(notificationDate);
                createLicenseNotifications(tenant, notificationDate);
                createUnusedSoftwareNotifications(notificationDate);
            } finally {
                TenantContext.clear();
            }
        }
    }

    private void createOfflineDeviceNotifications(
            final Instant now,
            final LocalDate notificationDate
    ) {
        for (final AgentDevice device : deviceRepository.findAllByOrderByLastSeenAtDesc()) {
            final long offlineDays = offlineDays(device, now);
            for (final int threshold : OFFLINE_THRESHOLDS) {
                if (offlineDays >= threshold) {
                    createOfflineDeviceNotification(
                            device,
                            threshold,
                            offlineDays,
                            notificationDate
                    );
                }
            }
        }
    }

    private long offlineDays(final AgentDevice device, final Instant now) {
        if (device.getLastSeenAt() == null) {
            return ChronoUnit.DAYS.between(device.getEnrolledAt(), now);
        }
        return Duration.between(device.getLastSeenAt(), now).toDays();
    }

    private void createOfflineDeviceNotification(
            final AgentDevice device,
            final int threshold,
            final long offlineDays,
            final LocalDate notificationDate
    ) {
        final String name = deviceName(device);
        notificationService.createGenerated(
                DEVICE_OFFLINE,
                "Device offline for " + threshold + " days",
                name + " has not checked in for " + offlineDays + " days.",
                AGENT_DEVICE_RESOURCE,
                device.getId(),
                threshold,
                notificationDate
        );
    }

    private String deviceName(final AgentDevice device) {
        if (device.getHostname() != null && !device.getHostname().isBlank()) {
            return device.getHostname();
        }
        if (device.getSerialNumber() != null && !device.getSerialNumber().isBlank()) {
            return device.getSerialNumber();
        }
        return "Agent device " + device.getId();
    }

    private void createWarrantyNotifications(final LocalDate notificationDate) {
        for (final Asset asset : assetRepository.findAll()) {
            if (asset.getWarrantyEndDate() == null
                    || asset.getWarrantyEndDate().isBefore(notificationDate)) {
                continue;
            }
            final long daysRemaining = ChronoUnit.DAYS
                    .between(notificationDate, asset.getWarrantyEndDate());
            for (final int threshold : EXPIRATION_THRESHOLDS) {
                if (daysRemaining <= threshold) {
                    createWarrantyNotification(asset, threshold, daysRemaining, notificationDate);
                }
            }
        }
    }

    private void createWarrantyNotification(
            final Asset asset,
            final int threshold,
            final long daysRemaining,
            final LocalDate notificationDate
    ) {
        notificationService.createGenerated(
                WARRANTY_EXPIRING,
                "Warranty expiring within " + threshold + " days",
                asset.getName() + " warranty expires in " + daysRemaining + " days.",
                ASSET_RESOURCE,
                asset.getId(),
                threshold,
                notificationDate
        );
    }

    private void createLicenseNotifications(final Tenant tenant, final LocalDate notificationDate) {
        for (final SoftwareLicenseEntitlement entitlement : entitlementRepository.findAll()) {
            if (entitlement.getExpiresOn() == null
                    || entitlement.getExpiresOn().isBefore(notificationDate)) {
                continue;
            }
            final long daysRemaining = ChronoUnit.DAYS
                    .between(notificationDate, entitlement.getExpiresOn());
            for (final int threshold : EXPIRATION_THRESHOLDS) {
                if (daysRemaining <= threshold) {
                    createLicenseNotification(
                            tenant,
                            entitlement,
                            threshold,
                            daysRemaining,
                            notificationDate
                    );
                }
            }
        }
    }

    private void createLicenseNotification(
            final Tenant tenant,
            final SoftwareLicenseEntitlement entitlement,
            final int threshold,
            final long daysRemaining,
            final LocalDate notificationDate
    ) {
        notificationService.createGenerated(
                LICENSE_EXPIRING,
                "License expiring within " + threshold + " days",
                licenseName(tenant, entitlement) + " license expires in " + daysRemaining
                        + " days.",
                LICENSE_RESOURCE,
                entitlement.getId(),
                threshold,
                notificationDate
        );
    }

    private String licenseName(final Tenant tenant, final SoftwareLicenseEntitlement entitlement) {
        final Optional<SoftwareProduct> product = productRepository
                .findByTenantIdAndId(tenant.getId(), entitlement.getProductId());
        return product.map(SoftwareProduct::getName)
                .orElse("Software entitlement " + entitlement.getId());
    }

    private void createUnusedSoftwareNotifications(final LocalDate notificationDate) {
        final Instant unusedBefore = notificationDate.atStartOfDay(clock.getZone()).toInstant()
                .minus(Duration.ofDays(UNUSED_SOFTWARE_THRESHOLD));
        for (final SoftwareInstallation software : installationRepository
                .findAllByTenantIdAndLastUsedAtBefore(
                        TenantContext.requireTenantId(),
                        unusedBefore
                )) {
            final long unusedDays = Duration.between(software.getLastUsedAt(), Instant.now(clock))
                    .toDays();
            notificationService.createGenerated(
                    SOFTWARE_UNUSED,
                    "Software unused for " + UNUSED_SOFTWARE_THRESHOLD + " days",
                    software.getName() + " has not been used for " + unusedDays + " days.",
                    SOFTWARE_INSTALLATION_RESOURCE,
                    software.getId(),
                    UNUSED_SOFTWARE_THRESHOLD,
                    notificationDate
            );
        }
    }
}
