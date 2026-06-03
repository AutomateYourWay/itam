package com.itam.itam.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import com.itam.itam.agent.AgentDevice;
import com.itam.itam.agent.AgentDeviceRepository;
import com.itam.itam.agent.AgentPatchStatus;
import com.itam.itam.agent.AgentPatchStatusRepository;
import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditActorType;
import com.itam.itam.audit.AuditLog;
import com.itam.itam.audit.AuditLogRepository;
import com.itam.itam.audit.AuditResourceType;
import com.itam.itam.audit.dto.AuditLogResponse;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.software.LicenseMetric;
import com.itam.itam.software.SoftwareLicenseEntitlement;
import com.itam.itam.software.SoftwareLicenseEntitlementRepository;
import com.itam.itam.software.SoftwareProduct;
import com.itam.itam.software.SoftwareProductRepository;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import com.itam.itam.tenant.TenantStatus;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class DashboardServiceIntegrationTest {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private AgentDeviceRepository agentDeviceRepository;

    @Autowired
    private AgentPatchStatusRepository patchStatusRepository;

    @Autowired
    private SoftwareLicenseEntitlementRepository entitlementRepository;

    @Autowired
    private SoftwareProductRepository softwareProductRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void dashboardAggregatesOnlyCurrentTenantData() {
        Tenant firstTenant = tenant(
                "Dashboard first tenant",
                "dashboard-first-" + System.nanoTime()
        );
        Tenant secondTenant = tenant(
                "Dashboard second tenant",
                "dashboard-second-" + System.nanoTime()
        );

        seedTenant(
                firstTenant,
                "First tenant laptop",
                AssetStatus.AVAILABLE,
                3,
                "First tenant activity",
                1
        );
        seedTenant(
                secondTenant,
                "Second tenant laptop",
                AssetStatus.CHECKED_OUT,
                99,
                "Second tenant activity",
                2
        );

        TenantContext.setTenant(firstTenant);
        DashboardResponse dashboard = dashboardService.get();

        assertThat(dashboard.assets()).containsEntry("totalAssets", 1L)
                .containsEntry("availableAssets", 1L).containsEntry("checkedOutAssets", 0L);
        assertThat(dashboard.agents()).containsEntry("onlineDevices", 1L)
                .containsEntry("devicesNeedingUpdates", 1L);
        assertThat(dashboard.licenses()).containsEntry("totalLicenses", 3L)
                .containsEntry("availableLicenses", 3L);
        assertThat(dashboard.recentActivity()).extracting(AuditLogResponse::resourceName)
                .contains("First tenant activity").doesNotContain("Second tenant activity");
    }

    private void seedTenant(
            Tenant tenant,
            String assetName,
            AssetStatus assetStatus,
            int licenseQuantity,
            String auditResourceName,
            int patchStatusCount
    ) {
        TenantContext.setTenant(tenant);
        assetRepository.saveAndFlush(new Asset(assetName, assetStatus));
        SoftwareProduct product = softwareProductRepository.saveAndFlush(
                new SoftwareProduct(
                        "Dashboard Publisher",
                        auditResourceName + " Product",
                        null,
                        auditResourceName.toLowerCase().replace(" ", "-")
                )
        );
        entitlementRepository.saveAndFlush(
                new SoftwareLicenseEntitlement(product.getId(), LicenseMetric.SEAT, licenseQuantity)
        );

        for (int index = 0; index < patchStatusCount; index++) {
            AgentDevice device = agentDeviceRepository
                    .saveAndFlush(new AgentDevice(tenant.getId(), "1.0." + index, Instant.now()));
            AgentPatchStatus patchStatus = new AgentPatchStatus(tenant.getId(), device.getId());
            patchStatus.update(null, null, null, null, null, 1, "NEEDS_UPDATE", Instant.now());
            patchStatusRepository.saveAndFlush(patchStatus);
        }

        auditLogRepository.saveAndFlush(
                new AuditLog(
                        tenant.getId(),
                        null,
                        AuditActorType.SYSTEM,
                        AuditAction.CREATE,
                        AuditResourceType.ASSET,
                        null,
                        auditResourceName,
                        null,
                        null,
                        null,
                        null
                )
        );
    }

    private Tenant tenant(String name, String subdomain) {
        return tenantRepository
                .saveAndFlush(new Tenant(name, subdomain, null, TenantStatus.ACTIVE));
    }
}
