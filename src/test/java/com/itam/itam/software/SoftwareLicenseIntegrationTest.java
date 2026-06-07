package com.itam.itam.software;

import static org.assertj.core.api.Assertions.assertThat;

import com.itam.itam.agent.SoftwareInstallation;
import com.itam.itam.agent.SoftwareInstallationRepository;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.software.dto.SoftwareCatalogItemResponse;
import com.itam.itam.software.dto.SoftwareComplianceSummaryResponse;
import com.itam.itam.software.dto.SoftwareLicenseEntitlementRequest;
import com.itam.itam.software.dto.SoftwareLicenseEntitlementResponse;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import com.itam.itam.tenant.TenantStatus;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SoftwareLicenseIntegrationTest {

    @Autowired
    private SoftwareService softwareService;

    @Autowired
    private SoftwareInstallationRepository softwareInstallationRepository;

    @Autowired
    private SoftwareProductRepository softwareProductRepository;

    @Autowired
    private TenantRepository tenantRepository;

    private Tenant tenant;

    @BeforeEach
    void setUp() {
        tenant = tenantRepository.saveAndFlush(
                new Tenant("Software SAM", "sam-" + UUID.randomUUID(), null, TenantStatus.ACTIVE)
        );
        TenantContext.setTenant(tenant);
    }

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void entitlementCreationAndUpdateReconcileAgainstDiscoveredInstallations() {
        final UUID firstDeviceId = UUID.randomUUID();
        final UUID secondDeviceId = UUID.randomUUID();
        softwareInstallationRepository.save(
                new SoftwareInstallation(
                        tenant.getId(),
                        firstDeviceId,
                        UUID.randomUUID(),
                        "Google Chrome",
                        "126",
                        "applications"
                )
        );
        softwareInstallationRepository.save(
                new SoftwareInstallation(
                        tenant.getId(),
                        secondDeviceId,
                        UUID.randomUUID(),
                        "Google Chrome",
                        "126",
                        "applications"
                )
        );

        final SoftwareComplianceSummaryResponse unlicensedSummary = softwareService
                .complianceSummary();
        assertThat(unlicensedSummary.unlicensedCount()).isEqualTo(1);
        assertThat(onlyProduct(unlicensedSummary).status())
                .isEqualTo(SoftwareComplianceStatus.UNLICENSED);
        assertThat(onlyProduct(unlicensedSummary).discoveredInstalls()).isEqualTo(2);

        final SoftwareLicenseEntitlementResponse entitlement = softwareService
                .createEntitlement(request(1, LocalDate.now().plusDays(20)));

        assertThat(entitlement.id()).isNotNull();
        assertThat(entitlement.productName()).isEqualTo("Google Chrome");
        assertThat(entitlement.quantity()).isEqualTo(1);

        final SoftwareComplianceSummaryResponse underLicensedSummary = softwareService
                .complianceSummary();
        final SoftwareCatalogItemResponse underLicensedProduct = onlyProduct(underLicensedSummary);
        assertThat(underLicensedProduct.status())
                .isEqualTo(SoftwareComplianceStatus.UNDER_LICENSED);
        assertThat(underLicensedProduct.entitledQuantity()).isEqualTo(1);
        assertThat(underLicensedProduct.expiringSoon()).isTrue();
        assertThat(underLicensedSummary.underLicensedCount()).isEqualTo(1);

        softwareService
                .updateEntitlement(entitlement.id(), request(2, LocalDate.now().plusDays(90)));

        final SoftwareComplianceSummaryResponse compliantSummary = softwareService
                .complianceSummary();
        final SoftwareCatalogItemResponse compliantProduct = onlyProduct(compliantSummary);
        assertThat(compliantProduct.status()).isEqualTo(SoftwareComplianceStatus.COMPLIANT);
        assertThat(compliantProduct.entitledQuantity()).isEqualTo(2);
        assertThat(compliantProduct.expiringSoon()).isFalse();
        assertThat(compliantSummary.compliantCount()).isEqualTo(1);
    }

    @Test
    void entitlementCreatedAfterDiscoveryUsesExistingAliasProduct() {
        softwareInstallationRepository.save(
                new SoftwareInstallation(
                        tenant.getId(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "VS Code",
                        "1.100",
                        "applications"
                )
        );

        assertThat(softwareService.catalog()).hasSize(1);
        softwareService.createEntitlement(
                request("Microsoft", "Visual Studio Code", 1, LocalDate.now().plusDays(90))
        );

        final SoftwareComplianceSummaryResponse summary = softwareService.complianceSummary();
        final SoftwareCatalogItemResponse product = onlyProduct(summary);
        assertThat(product.productName()).isEqualTo("Visual Studio Code");
        assertThat(product.discoveredInstalls()).isEqualTo(1);
        assertThat(product.entitledQuantity()).isEqualTo(1);
        assertThat(product.status()).isEqualTo(SoftwareComplianceStatus.COMPLIANT);
    }

    @Test
    void discoveryCreatedAfterEntitlementUsesExistingAliasProduct() {
        softwareService.createEntitlement(
                request("Microsoft", "Visual Studio Code", 1, LocalDate.now().plusDays(90))
        );
        softwareInstallationRepository.save(
                new SoftwareInstallation(
                        tenant.getId(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "VS Code",
                        "1.100",
                        "applications"
                )
        );

        final SoftwareComplianceSummaryResponse summary = softwareService.complianceSummary();
        final SoftwareCatalogItemResponse product = onlyProduct(summary);
        assertThat(product.productName()).isEqualTo("Visual Studio Code");
        assertThat(product.discoveredInstalls()).isEqualTo(1);
        assertThat(product.entitledQuantity()).isEqualTo(1);
        assertThat(product.status()).isEqualTo(SoftwareComplianceStatus.COMPLIANT);
    }

    @Test
    void catalogRepairsExistingAliasDuplicateProducts() {
        final SoftwareProduct discoveredProduct = softwareProductRepository
                .save(new SoftwareProduct(null, "VS Code", null, "vs code|"));
        final SoftwareProduct entitledProduct = softwareProductRepository.save(
                new SoftwareProduct("Microsoft", "Visual Studio Code", null, "visual studio code|")
        );
        softwareService.createEntitlement(
                new SoftwareLicenseEntitlementRequest(
                        entitledProduct.getId(),
                        "Microsoft",
                        "Visual Studio Code",
                        null,
                        LicenseMetric.DEVICE,
                        1,
                        "SAM-2026-002",
                        LocalDate.now().minusDays(1),
                        LocalDate.now().plusDays(90),
                        null,
                        null,
                        "USD",
                        "IT Operations",
                        null
                )
        );
        softwareInstallationRepository.save(
                new SoftwareInstallation(
                        tenant.getId(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        discoveredProduct.getName(),
                        "1.100",
                        "applications"
                )
        );

        final SoftwareComplianceSummaryResponse summary = softwareService.complianceSummary();
        final SoftwareCatalogItemResponse product = onlyProduct(summary);
        assertThat(product.productName()).isEqualTo("Visual Studio Code");
        assertThat(product.discoveredInstalls()).isEqualTo(1);
        assertThat(product.entitledQuantity()).isEqualTo(1);
        assertThat(softwareProductRepository.findAllByTenantIdOrderByNameAsc(tenant.getId()))
                .hasSize(1);
    }

    private SoftwareLicenseEntitlementRequest request(
            final int quantity,
            final LocalDate expiresOn
    ) {
        return request("Google", "Google Chrome", quantity, expiresOn);
    }

    private SoftwareLicenseEntitlementRequest request(
            final String publisher,
            final String productName,
            final int quantity,
            final LocalDate expiresOn
    ) {
        return new SoftwareLicenseEntitlementRequest(
                null,
                publisher,
                productName,
                null,
                LicenseMetric.DEVICE,
                quantity,
                "SAM-2026-001",
                LocalDate.now().minusDays(1),
                expiresOn,
                null,
                null,
                "USD",
                "IT Operations",
                null
        );
    }

    private SoftwareCatalogItemResponse onlyProduct(
            final SoftwareComplianceSummaryResponse summary
    ) {
        assertThat(summary.products()).hasSize(1);
        return summary.products().getFirst();
    }
}
