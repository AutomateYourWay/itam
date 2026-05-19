package com.itam.itam.common.tenant;

import static org.assertj.core.api.Assertions.assertThat;

import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import com.itam.itam.tenant.TenantStatus;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class TenantIsolationIntegrationTest {

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private AssetRepository assetRepository;

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void autoAssignsTenantAndFiltersRepositoryAccessToCurrentTenant() {
        Tenant firstTenant = tenant("First tenant", "first-" + System.nanoTime());
        Tenant secondTenant = tenant("Second tenant", "second-" + System.nanoTime());

        TenantContext.setTenant(firstTenant);
        Asset firstAsset = assetRepository
                .saveAndFlush(new Asset("First laptop", AssetStatus.AVAILABLE));

        TenantContext.setTenant(secondTenant);
        Asset secondAsset = assetRepository
                .saveAndFlush(new Asset("Second laptop", AssetStatus.AVAILABLE));

        TenantContext.setTenant(firstTenant);
        List<Asset> visibleAssets = assetRepository.findAllByOrderByNameAsc();

        assertThat(firstAsset.getTenantId()).isEqualTo(firstTenant.getId());
        assertThat(secondAsset.getTenantId()).isEqualTo(secondTenant.getId());
        assertThat(visibleAssets).extracting(Asset::getId).contains(firstAsset.getId());
        assertThat(visibleAssets).extracting(Asset::getId).doesNotContain(secondAsset.getId());
        assertThat(assetRepository.findById(secondAsset.getId())).isEmpty();
    }

    private Tenant tenant(String name, String subdomain) {
        return tenantRepository
                .saveAndFlush(new Tenant(name, subdomain, null, TenantStatus.ACTIVE));
    }
}
