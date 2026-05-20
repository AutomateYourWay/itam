package com.itam.itam.common.csv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.common.csv.dto.CsvCommitResponse;
import com.itam.itam.common.csv.dto.CsvExportRequest;
import com.itam.itam.common.csv.dto.CsvImportOptions;
import com.itam.itam.common.csv.dto.CsvImportPreviewResponse;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.location.Location;
import com.itam.itam.location.LocationRepository;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import com.itam.itam.tenant.TenantStatus;
import com.itam.itam.user.User;
import com.itam.itam.user.UserRepository;
import com.itam.itam.user.UserRole;
import com.itam.itam.user.UserStatus;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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

    @Autowired
    private CsvImportSessionRepository sessionRepository;

    @Autowired
    private UserRepository userRepository;

    private Location location;
    private User user;

    @BeforeEach
    void setUp() {
        Tenant tenant = tenantRepository.saveAndFlush(
                new Tenant("CSV", "csv-" + System.nanoTime(), null, TenantStatus.ACTIVE)
        );
        TenantContext.setTenant(tenant);
        user = userRepository.saveAndFlush(
                new User(
                        "CSV",
                        "Uploader",
                        "csv-" + System.nanoTime() + "@example.test",
                        UserRole.ADMIN,
                        "hash",
                        UserStatus.ACTIVE
                )
        );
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

        final CsvImportPreviewResponse preview = csvTransferService
                .preview("assets", file(csv), options(), user.getId());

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

        final CsvImportPreviewResponse preview = csvTransferService
                .preview("assets", file(csv), options(), user.getId());

        assertThat(preview.totalRows()).isEqualTo(4);
        assertThat(preview.validRows()).isEqualTo(2);
        assertThat(preview.invalidRows()).isEqualTo(2);
        assertThat(rowRepository.findAll()).hasSize(2);

        final CsvCommitResponse commit = csvTransferService
                .commit("assets", preview.importId(), user.getId());

        assertThat(commit.totalRows()).isEqualTo(4);
        assertThat(commit.createdRows()).isEqualTo(2);
        assertThat(commit.invalidRows()).isEqualTo(2);
        assertThat(commit.errors()).isEmpty();
        assertThat(rowRepository.findAll()).isEmpty();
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

        final CsvImportPreviewResponse preview = csvTransferService
                .preview("assets", file(csv), options(), user.getId());
        final CsvCommitResponse commit = csvTransferService
                .commit("assets", preview.importId(), user.getId());

        assertThat(commit.importId()).isEqualTo(preview.importId());
        assertThat(commit.createdRows()).isEqualTo(2);
        assertThat(commit.errors()).isEmpty();
        assertThat(assetRepository.findAll()).hasSize(2);
        assertThat(rowRepository.findAll()).isEmpty();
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

    @Test
    void previewReplacesPreviousStagingForSameUserAndCancelDeletesStagedData() {
        String firstCsv = """
                Asset Name,AIN,Status,Location ID,Purchase Price
                Laptop,CSV-REPLACE-1,AVAILABLE,%s,1200.00
                Monitor,CSV-REPLACE-2,AVAILABLE,%s,300.00
                """.formatted(location.getId(), location.getId());
        String secondCsv = """
                Asset Name,AIN,Status,Location ID,Purchase Price
                Phone,CSV-REPLACE-3,AVAILABLE,%s,500.00
                """.formatted(location.getId());

        final CsvImportPreviewResponse firstPreview = csvTransferService
                .preview("assets", file(firstCsv), options(), user.getId());
        assertThat(rowRepository.findAll()).hasSize(2);

        final CsvImportPreviewResponse secondPreview = csvTransferService
                .preview("assets", file(secondCsv), options(), user.getId());

        assertThat(sessionRepository.findById(firstPreview.importId())).isEmpty();
        assertThat(rowRepository.findAll()).hasSize(1);

        csvTransferService.cancel("assets", secondPreview.importId(), user.getId());

        assertThat(sessionRepository.findById(secondPreview.importId())).isEmpty();
        assertThat(rowRepository.findAll()).isEmpty();
    }

    @Test
    void previewRejectsBadImportRequestsBeforeStaging() {
        final String csv = validCsv("CSV-BAD-REQUEST");

        assertThatThrownBy(
                () -> csvTransferService.preview("unknown", file(csv), options(), user.getId())
        ).isInstanceOf(BadRequestException.class).hasMessageContaining("Unsupported CSV model");

        assertThatThrownBy(
                () -> csvTransferService.preview("assets", file(csv), null, user.getId())
        ).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("columns mapping is required");

        assertThatThrownBy(
                () -> csvTransferService.preview(
                        "assets",
                        file(csv),
                        new CsvImportOptions(Map.of("unknown", "Asset Name"), null),
                        user.getId()
                )
        ).isInstanceOf(BadRequestException.class).hasMessageContaining("Unknown import fields");

        assertThatThrownBy(
                () -> csvTransferService.preview(
                        "assets",
                        file(csv),
                        new CsvImportOptions(Map.of("name", "Missing Header"), null),
                        user.getId()
                )
        ).isInstanceOf(BadRequestException.class).hasMessageContaining("CSV columns not found");

        assertThatThrownBy(
                () -> csvTransferService.preview("assets", emptyFile(), options(), user.getId())
        ).isInstanceOf(BadRequestException.class).hasMessageContaining("CSV file is required");

        assertThat(rowRepository.findAll()).isEmpty();
        assertThat(sessionRepository.findAll()).isEmpty();
    }

    @Test
    void previewReportsParserAndBusinessValidationErrors() {
        final String csv = """
                Asset Name,AIN,Status,Location ID,Purchase Price,Salvage Value,Purchased On,Vendor ID
                Laptop,CSV-INVALID-1,LOST,not-a-uuid,not-money,-1.00,19-05-2026,not-a-vendor
                Monitor,CSV-INVALID-2,AVAILABLE,%s,1200.00,100.00,2026-05-19,%s
                """
                .formatted(UUID.randomUUID(), UUID.randomUUID());

        final CsvImportOptions options = new CsvImportOptions(
                orderedMap(
                        "name",
                        "Asset Name",
                        "ain",
                        "AIN",
                        "status",
                        "Status",
                        "locationId",
                        "Location ID",
                        "purchasePrice",
                        "Purchase Price",
                        "salvageValue",
                        "Salvage Value",
                        "purchasedOn",
                        "Purchased On",
                        "vendorId",
                        "Vendor ID"
                ),
                null
        );

        final CsvImportPreviewResponse preview = csvTransferService
                .preview("assets", file(csv), options, user.getId());

        assertThat(preview.totalRows()).isEqualTo(2);
        assertThat(preview.validRows()).isZero();
        assertThat(preview.invalidRows()).isEqualTo(2);
        assertThat(preview.errors()).extracting("field").contains(
                "status",
                "locationId",
                "purchasePrice",
                "salvageValue",
                "purchasedOn",
                "vendorId"
        );
        assertThat(rowRepository.findAll()).isEmpty();
    }

    @Test
    void previewRejectsExistingAinAndDuplicateAinInCsv() {
        saveAsset("Existing", "CSV-EXISTING", AssetStatus.AVAILABLE);
        final String csv = """
                Asset Name,AIN,Status,Location ID,Purchase Price
                Laptop,CSV-EXISTING,AVAILABLE,%s,1200.00
                Monitor,CSV-DUPLICATE,AVAILABLE,%s,300.00
                Keyboard,csv-duplicate,AVAILABLE,%s,30.00
                """.formatted(location.getId(), location.getId(), location.getId());

        final CsvImportPreviewResponse preview = csvTransferService
                .preview("assets", file(csv), options(), user.getId());

        assertThat(preview.validRows()).isZero();
        assertThat(preview.invalidRows()).isEqualTo(3);
        assertThat(preview.errors()).extracting("message").contains(
                "Asset AIN is already in use for this tenant",
                "Asset AIN is duplicated in this CSV"
        );
        assertThat(rowRepository.findAll()).isEmpty();
    }

    @Test
    void commitRerunsValidationAndSkipsRowsThatBecameInvalidAfterPreview() {
        final CsvImportPreviewResponse preview = csvTransferService
                .preview("assets", file(validCsv("CSV-STALE")), options(), user.getId());
        saveAsset("Competing asset", "CSV-STALE", AssetStatus.AVAILABLE);

        final CsvCommitResponse commit = csvTransferService
                .commit("assets", preview.importId(), user.getId());

        assertThat(commit.totalRows()).isEqualTo(1);
        assertThat(commit.createdRows()).isZero();
        assertThat(commit.invalidRows()).isEqualTo(1);
        assertThat(commit.errors()).extracting("message")
                .contains("Asset AIN is already in use for this tenant");
        assertThat(assetRepository.findAll()).extracting("ain").containsExactly("CSV-STALE");
    }

    @Test
    void wrongUserCannotCommitOrCancelAnotherUsersImport() {
        final User otherUser = user("Other", "Uploader");
        final CsvImportPreviewResponse preview = csvTransferService
                .preview("assets", file(validCsv("CSV-OWNED")), options(), user.getId());

        assertThatThrownBy(
                () -> csvTransferService.commit("assets", preview.importId(), otherUser.getId())
        ).isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("CSV import not found");

        assertThatThrownBy(
                () -> csvTransferService.cancel("assets", preview.importId(), otherUser.getId())
        ).isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("CSV import not found");

        assertThat(sessionRepository.findById(preview.importId())).isPresent();
        assertThat(rowRepository.findAll()).hasSize(1);
        assertThat(assetRepository.findAll()).isEmpty();
    }

    @Test
    void differentUsersCanStageSameModelConcurrently() {
        final User otherUser = user("Parallel", "Uploader");

        final CsvImportPreviewResponse firstPreview = csvTransferService
                .preview("assets", file(validCsv("CSV-PARALLEL-1")), options(), user.getId());
        final CsvImportPreviewResponse secondPreview = csvTransferService
                .preview("assets", file(validCsv("CSV-PARALLEL-2")), options(), otherUser.getId());

        assertThat(firstPreview.importId()).isNotEqualTo(secondPreview.importId());
        assertThat(sessionRepository.findAll()).hasSize(2);
        assertThat(rowRepository.findAll()).hasSize(2);
    }

    @Test
    void commitRejectsExpiredAlreadyCommittedAndWrongModelImports() {
        final CsvImportPreviewResponse preview = csvTransferService
                .preview("assets", file(validCsv("CSV-DOUBLE-COMMIT")), options(), user.getId());
        csvTransferService.commit("assets", preview.importId(), user.getId());

        assertThatThrownBy(
                () -> csvTransferService.commit("assets", preview.importId(), user.getId())
        ).isInstanceOf(ConflictException.class).hasMessageContaining("already been committed");

        final CsvImportSession expired = sessionRepository.saveAndFlush(
                new CsvImportSession("assets", user.getId(), 1, 1, 0, Instant.now().minusSeconds(1))
        );
        rowRepository.saveAndFlush(
                new CsvImportRow(
                        expired.getId(),
                        2,
                        "{\"name\":\"Expired\",\"ain\":\"CSV-EXPIRED\",\"status\":\"AVAILABLE\"}"
                )
        );

        assertThatThrownBy(() -> csvTransferService.commit("assets", expired.getId(), user.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("expired");

        assertThatThrownBy(
                () -> csvTransferService.commit("unknown", expired.getId(), user.getId())
        ).isInstanceOf(BadRequestException.class).hasMessageContaining("Unsupported CSV model");
    }

    @Test
    void exportRejectsUnknownModelAndUnknownColumnsAndSupportsDefaultColumns() {
        final CsvImportPreviewResponse preview = csvTransferService
                .preview("assets", file(validCsv("CSV-EXPORT")), options(), user.getId());
        csvTransferService.commit("assets", preview.importId(), user.getId());

        assertThatThrownBy(
                () -> csvTransferService.export(
                        "unknown",
                        new CsvExportRequest(List.of("name")),
                        new ByteArrayOutputStream()
                )
        ).isInstanceOf(BadRequestException.class).hasMessageContaining("Unsupported CSV model");

        assertThatThrownBy(
                () -> csvTransferService.export(
                        "assets",
                        new CsvExportRequest(List.of("name", "nope")),
                        new ByteArrayOutputStream()
                )
        ).isInstanceOf(BadRequestException.class).hasMessageContaining("Unknown export fields");

        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        csvTransferService.export("assets", new CsvExportRequest(List.of()), out);

        final String export = out.toString(StandardCharsets.UTF_8);
        assertThat(export).contains("Name,SEQS Number,Location ID,Status,AIN");
        assertThat(export).contains("CSV-EXPORT");
    }

    private MockMultipartFile file(final String csv) {
        return new MockMultipartFile(
                "file",
                "assets.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8)
        );
    }

    private MockMultipartFile emptyFile() {
        return new MockMultipartFile("file", "assets.csv", "text/csv", new byte[0]);
    }

    private String validCsv(final String ain) {
        return """
                Asset Name,AIN,Status,Location ID,Purchase Price
                Laptop,%s,AVAILABLE,%s,1200.00
                """.formatted(ain, location.getId());
    }

    private User user(final String firstName, final String lastName) {
        return userRepository.saveAndFlush(
                new User(
                        firstName,
                        lastName,
                        firstName.toLowerCase() + "-" + System.nanoTime() + "@example.test",
                        UserRole.ADMIN,
                        "hash",
                        UserStatus.ACTIVE
                )
        );
    }

    private void saveAsset(final String name, final String ain, final AssetStatus status) {
        final Asset asset = new Asset(name, status);
        asset.update(
                name,
                null,
                location.getId(),
                status,
                ain,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        assetRepository.saveAndFlush(asset);
    }

    private Map<String, String> orderedMap(final String... keysAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            values.put(keysAndValues[i], keysAndValues[i + 1]);
        }
        return values;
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
