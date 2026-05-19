package com.itam.itam.common.csv;

import static org.assertj.core.api.Assertions.assertThat;

import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.common.csv.dto.CsvExportRequest;
import com.itam.itam.common.csv.dto.CsvImportOptions;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.location.Location;
import com.itam.itam.location.LocationRepository;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import com.itam.itam.tenant.TenantStatus;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class CsvTransferServiceIntegrationTest {

    @Autowired
    private CsvTransferService csvTransferService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private CsvImportRowRepository rowRepository;

    private Location location;

    @BeforeEach
    void setUp() {
        Tenant tenant = tenantRepository.saveAndFlush(
                new Tenant("CSV", "csv-" + System.nanoTime(), null, TenantStatus.ACTIVE)
        );
        TenantContext.setTenant(tenant);
        location = locationRepository.saveAndFlush(new Location("CSV HQ"));
    }

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void previewReportsAllErrorsWithoutCreatingAssets() {
        String csv = """
                Asset Name,AIN,Status,Location ID,Purchase Price
                ,AIN-1,AVAILABLE,%s,12.50
                Laptop,AIN-2,CHECKED_OUT,%s,not-money
                Monitor,AIN-2,AVAILABLE,%s,200.00
                Keyboard,AIN-2,AVAILABLE,%s,30.00
                """
                .formatted(location.getId(), location.getId(), location.getId(), location.getId());

        var preview = csvTransferService.preview("assets", file(csv), options());

        assertThat(preview.importId()).isNotNull();
        assertThat(preview.totalRows()).isEqualTo(4);
        assertThat(preview.validRows()).isZero();
        assertThat(preview.invalidRows()).isEqualTo(4);
        assertThat(preview.errors()).extracting("field")
                .contains("name", "status", "purchasePrice", "ain");
        assertThat(rowRepository.findAll()).isEmpty();
        assertThat(assetRepository.findAll()).isEmpty();
    }

    @Test
    void previewStagesOnlyValidRowsAndCommitCreatesValidSubset() {
        String csv = """
                Asset Name,AIN,Status,Location ID,Purchase Price
                Laptop,CSV-MIX-1,AVAILABLE,%s,1200.00
                ,CSV-MIX-2,AVAILABLE,%s,30.00
                Monitor,CSV-MIX-3,MAINTENANCE,%s,300.00
                Phone,CSV-MIX-4,CHECKED_OUT,%s,500.00
                """
                .formatted(location.getId(), location.getId(), location.getId(), location.getId());

        var preview = csvTransferService.preview("assets", file(csv), options());

        assertThat(preview.totalRows()).isEqualTo(4);
        assertThat(preview.validRows()).isEqualTo(2);
        assertThat(preview.invalidRows()).isEqualTo(2);
        assertThat(rowRepository.findAll()).hasSize(2);

        var commit = csvTransferService.commit("assets", preview.importId());

        assertThat(commit.totalRows()).isEqualTo(4);
        assertThat(commit.createdRows()).isEqualTo(2);
        assertThat(commit.invalidRows()).isEqualTo(2);
        assertThat(commit.errors()).isEmpty();
        assertThat(assetRepository.findAll()).extracting("ain")
                .containsExactlyInAnyOrder("CSV-MIX-1", "CSV-MIX-3");
    }

    @Test
    void commitCreatesAssetsAndExportWritesSelectedColumns() throws Exception {
        String csv = """
                Asset Name,AIN,Status,Location ID,Purchase Price
                Laptop,CSV-AIN-1,AVAILABLE,%s,1200.00
                Monitor,CSV-AIN-2,MAINTENANCE,%s,300.00
                """.formatted(location.getId(), location.getId());

        var preview = csvTransferService.preview("assets", file(csv), options());
        var commit = csvTransferService.commit("assets", preview.importId());

        assertThat(commit.importId()).isEqualTo(preview.importId());
        assertThat(commit.createdRows()).isEqualTo(2);
        assertThat(commit.errors()).isEmpty();
        assertThat(assetRepository.findAll()).hasSize(2);
        assertThat(assetRepository.findAll()).extracting("status")
                .containsExactlyInAnyOrder(AssetStatus.AVAILABLE, AssetStatus.MAINTENANCE);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        csvTransferService
                .export("assets", new CsvExportRequest(List.of("name", "ain", "status")), out);

        String export = out.toString(StandardCharsets.UTF_8);
        assertThat(export).contains("Name,AIN,Status");
        assertThat(export).contains("Laptop,CSV-AIN-1,AVAILABLE");
        assertThat(export).contains("Monitor,CSV-AIN-2,MAINTENANCE");
    }

    private MockMultipartFile file(final String csv) {
        return new MockMultipartFile(
                "file",
                "assets.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8)
        );
    }

    private CsvImportOptions options() {
        return new CsvImportOptions(
                Map.of(
                        "name",
                        "Asset Name",
                        "ain",
                        "AIN",
                        "status",
                        "Status",
                        "locationId",
                        "Location ID",
                        "purchasePrice",
                        "Purchase Price"
                ),
                null
        );
    }
}
