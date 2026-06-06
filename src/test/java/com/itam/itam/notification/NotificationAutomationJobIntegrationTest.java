package com.itam.itam.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.itam.itam.agent.AgentDevice;
import com.itam.itam.agent.AgentDeviceRepository;
import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.software.LicenseMetric;
import com.itam.itam.software.SoftwareLicenseEntitlement;
import com.itam.itam.software.SoftwareLicenseEntitlementRepository;
import com.itam.itam.software.SoftwareProduct;
import com.itam.itam.software.SoftwareProductRepository;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import com.itam.itam.tenant.TenantStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class NotificationAutomationJobIntegrationTest {

    @Autowired
    private NotificationAutomationJob notificationAutomationJob;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private AgentDeviceRepository deviceRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private SoftwareProductRepository productRepository;

    @Autowired
    private SoftwareLicenseEntitlementRepository entitlementRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private Clock clock;

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void evaluateDeviceConnectivity_whenThresholdsMatch_createsTenantScopedNotificationsOncePerDay() {
        final Tenant firstTenant = tenant("Notification first tenant");
        final Tenant secondTenant = tenant("Notification second tenant");

        seedTenant(firstTenant, true);
        seedTenant(secondTenant, false);
        TenantContext.clear();

        notificationAutomationJob.evaluateOperationalAlerts();
        notificationAutomationJob.evaluateOperationalAlerts();

        TenantContext.setTenant(firstTenant);
        assertThat(notificationRepository.findAllByOrderByCreatedAtDesc()).hasSize(8);
        assertThat(notificationRepository.findAllByOrderByCreatedAtDesc())
                .extracting(Notification::getType).containsExactlyInAnyOrder(
                        "DEVICE_OFFLINE",
                        "DEVICE_OFFLINE",
                        "DEVICE_OFFLINE",
                        "WARRANTY_EXPIRING",
                        "WARRANTY_EXPIRING",
                        "WARRANTY_EXPIRING",
                        "LICENSE_EXPIRING",
                        "LICENSE_EXPIRING"
                );

        TenantContext.setTenant(secondTenant);
        assertThat(notificationRepository.findAllByOrderByCreatedAtDesc()).hasSize(3);
        assertThat(notificationRepository.findAllByOrderByCreatedAtDesc())
                .extracting(Notification::getType).containsOnly("DEVICE_OFFLINE");
    }

    private Tenant tenant(final String name) {
        return tenantRepository.saveAndFlush(
                new Tenant(
                        name,
                        name.toLowerCase().replace(" ", "-") + "-" + UUID.randomUUID(),
                        null,
                        TenantStatus.ACTIVE
                )
        );
    }

    private void seedTenant(final Tenant tenant, final boolean includeWarrantyAndLicense) {
        TenantContext.setTenant(tenant);
        final Instant now = Instant.now(clock);
        final LocalDate today = LocalDate.now(clock);
        deviceRepository.saveAndFlush(
                new AgentDevice(tenant.getId(), "1.0.0", now.minus(31, ChronoUnit.DAYS))
        );

        if (!includeWarrantyAndLicense) {
            return;
        }

        final Asset asset = new Asset("Warranty laptop", AssetStatus.AVAILABLE);
        asset.update(
                "Warranty laptop",
                null,
                null,
                AssetStatus.AVAILABLE,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                today.minusYears(1),
                today.plusDays(7),
                null
        );
        assetRepository.saveAndFlush(asset);

        final SoftwareProduct product = productRepository.saveAndFlush(
                new SoftwareProduct(
                        "Notification Publisher",
                        "Notification Suite",
                        null,
                        "notification-suite"
                )
        );
        final SoftwareLicenseEntitlement entitlement = new SoftwareLicenseEntitlement(
                product.getId(),
                LicenseMetric.SEAT,
                10
        );
        entitlement.update(
                product.getId(),
                LicenseMetric.SEAT,
                10,
                "NOTIFY-001",
                today.minusDays(1),
                today.plusDays(30),
                null,
                null,
                "USD",
                "IT",
                null
        );
        entitlementRepository.saveAndFlush(entitlement);
    }
}
