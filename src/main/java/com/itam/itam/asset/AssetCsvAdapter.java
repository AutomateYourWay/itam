package com.itam.itam.asset;

import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.common.csv.CsvField;
import com.itam.itam.common.csv.CsvImportCandidate;
import com.itam.itam.common.csv.CsvModelAdapter;
import com.itam.itam.common.csv.CsvRowErrorCollector;
import com.itam.itam.location.LocationRepository;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Iterator;
import java.util.stream.Stream;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Component;

/** CSV adapter for tenant-scoped assets. */
@Component
public class AssetCsvAdapter implements CsvModelAdapter<AssetRequest> {

    private static final int BATCH_SIZE = 500;

    private final AssetRepository assetRepository;
    private final LocationRepository locationRepository;
    private final EntityManager entityManager;
    private final List<CsvField<AssetRequest>> fields;

    public AssetCsvAdapter(
            final AssetRepository assetRepository,
            final LocationRepository locationRepository,
            final EntityManager entityManager
    ) {
        this.assetRepository = assetRepository;
        this.locationRepository = locationRepository;
        this.entityManager = entityManager;
        this.fields = List.of(
                field("name", "Name", "string", true, AssetRequest::name),
                field("seqsNum", "SEQS Number", "string", false, AssetRequest::seqsNum),
                field("locationId", "Location ID", "uuid", false, AssetRequest::locationId),
                field("status", "Status", "enum", true, AssetRequest::status),
                field("ain", "AIN", "string", false, AssetRequest::ain),
                field("description", "Description", "string", false, AssetRequest::description),
                field("manufacturer", "Manufacturer", "string", false, AssetRequest::manufacturer),
                field(
                        "biosSerialNumber",
                        "BIOS Serial Number",
                        "string",
                        false,
                        AssetRequest::biosSerialNumber
                ),
                field(
                        "purchasePrice",
                        "Purchase Price",
                        "decimal",
                        false,
                        AssetRequest::purchasePrice
                ),
                field(
                        "salvageValue",
                        "Salvage Value",
                        "decimal",
                        false,
                        AssetRequest::salvageValue
                ),
                field("purchasedOn", "Purchased On", "date", false, AssetRequest::purchasedOn),
                field("vendorId", "Vendor ID", "uuid", false, AssetRequest::vendorId)
        );
    }

    @Override
    public String model() {
        return "assets";
    }

    @Override
    public List<CsvField<AssetRequest>> fields() {
        return fields;
    }

    @Override
    public AssetRequest parse(
            final long rowNumber,
            final Map<String, String> rawValues,
            final CsvRowErrorCollector errors
    ) {
        return new AssetRequest(
                text(rawValues, "name"),
                text(rawValues, "seqsNum"),
                uuid(rawValues, "locationId", errors),
                assetStatus(rawValues, errors),
                text(rawValues, "ain"),
                text(rawValues, "description"),
                text(rawValues, "manufacturer"),
                text(rawValues, "biosSerialNumber"),
                decimal(rawValues, "purchasePrice", errors),
                decimal(rawValues, "salvageValue", errors),
                date(rawValues, "purchasedOn", errors),
                null,
                null,
                uuid(rawValues, "vendorId", errors),
                List.of()
        );
    }

    @Override
    public void validateImport(final List<CsvImportCandidate<AssetRequest>> candidates) {
        validateStatuses(candidates);
        validateLocations(candidates);
        validateAins(candidates);
    }

    @Override
    public int createAll(final List<AssetRequest> items) {
        int created = 0;
        List<Asset> batch = new ArrayList<>(Math.min(BATCH_SIZE, items.size()));
        for (AssetRequest request : items) {
            Asset asset = new Asset(request.name(), request.status());
            asset.update(
                    request.name(),
                    request.seqsNum(),
                    request.locationId(),
                    request.status(),
                    request.ain(),
                    request.description(),
                    request.manufacturer(),
                    request.biosSerialNumber(),
                    request.purchasePrice(),
                    request.salvageValue(),
                    request.purchasedOn(),
                    request.warrantyStartDate(),
                    request.warrantyEndDate(),
                    request.vendorId()
            );
            batch.add(asset);
            if (batch.size() == BATCH_SIZE) {
                created += saveBatch(batch);
            }
        }
        if (!batch.isEmpty()) {
            created += saveBatch(batch);
        }
        return created;
    }

    @Override
    public void writeExport(
            final CSVPrinter printer,
            final List<CsvField<AssetRequest>> selectedFields
    ) {
        try (Stream<Asset> assets = assetRepository.streamAllByOrderByNameAsc()) {
            final Iterator<Asset> iterator = assets.iterator();
            while (iterator.hasNext()) {
                final Asset asset = iterator.next();
                final AssetRequest row = new AssetRequest(
                        asset.getName(),
                        asset.getSeqsNum(),
                        asset.getLocationId(),
                        asset.getStatus(),
                        asset.getAin(),
                        asset.getDescription(),
                        asset.getManufacturer(),
                        asset.getBiosSerialNumber(),
                        asset.getPurchasePrice(),
                        asset.getSalvageValue(),
                        asset.getPurchasedOn(),
                        asset.getWarrantyStartDate(),
                        asset.getWarrantyEndDate(),
                        asset.getVendorId(),
                        List.of()
                );
                printer.printRecord(
                        selectedFields.stream().map(field -> field.exporter().apply(row)).toList()
                );
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void validateStatuses(final List<CsvImportCandidate<AssetRequest>> candidates) {
        for (CsvImportCandidate<AssetRequest> candidate : candidates) {
            if (candidate.item() != null && candidate.item().status() == AssetStatus.CHECKED_OUT) {
                candidate.addError(
                        "status",
                        "status",
                        "Use the checkout endpoint to set an asset to CHECKED_OUT"
                );
            }
        }
    }

    private void validateLocations(final List<CsvImportCandidate<AssetRequest>> candidates) {
        Set<UUID> requested = new HashSet<>();
        candidates.stream().filter(CsvImportCandidate::valid).map(CsvImportCandidate::item)
                .map(AssetRequest::locationId).filter(Objects::nonNull).forEach(requested::add);
        if (requested.isEmpty()) {
            return;
        }
        Set<UUID> existing = new HashSet<>();
        locationRepository.findAllById(requested)
                .forEach(location -> existing.add(location.getId()));
        candidates.stream().filter(CsvImportCandidate::valid)
                .filter(
                        candidate -> candidate.item().locationId() != null
                                && !existing.contains(candidate.item().locationId())
                )
                .forEach(
                        candidate -> candidate.addError(
                                "locationId",
                                "locationId",
                                "Location not found: " + candidate.item().locationId()
                        )
                );
    }

    private void validateAins(final List<CsvImportCandidate<AssetRequest>> candidates) {
        Map<String, List<CsvImportCandidate<AssetRequest>>> byAin = new HashMap<>();
        candidates.stream().filter(CsvImportCandidate::valid)
                .filter(
                        candidate -> candidate.item().ain() != null
                                && !candidate.item().ain().isBlank()
                )
                .forEach(
                        candidate -> byAin.computeIfAbsent(
                                candidate.item().ain().toLowerCase(Locale.ROOT),
                                key -> new ArrayList<>()
                        ).add(candidate)
                );
        byAin.values().stream().filter(rows -> rows.size() > 1).flatMap(List::stream).forEach(
                candidate -> candidate.addError("ain", "ain", "Asset AIN is duplicated in this CSV")
        );
        if (byAin.isEmpty()) {
            return;
        }
        Set<String> existing = new HashSet<>(assetRepository.findExistingLowerAins(byAin.keySet()));
        byAin.entrySet().stream().filter(entry -> existing.contains(entry.getKey())).flatMap(
                entry -> entry.getValue().stream()
        ).forEach(
                candidate -> candidate
                        .addError("ain", "ain", "Asset AIN is already in use for this tenant")
        );
    }

    private int saveBatch(final List<Asset> batch) {
        assetRepository.saveAll(batch);
        assetRepository.flush();
        entityManager.clear();
        int saved = batch.size();
        batch.clear();
        return saved;
    }

    private CsvField<AssetRequest> field(
            final String name,
            final String label,
            final String type,
            final boolean required,
            final java.util.function.Function<AssetRequest, Object> exporter
    ) {
        return new CsvField<>(name, label, type, required, true, true, exporter);
    }

    private String text(final Map<String, String> values, final String field) {
        String value = values.get(field);
        return value == null || value.isBlank() ? null : value;
    }

    private UUID uuid(
            final Map<String, String> values,
            final String field,
            final CsvRowErrorCollector errors
    ) {
        String value = text(values, field);
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            errors.add(field, field, "Must be a valid UUID");
            return null;
        }
    }

    private BigDecimal decimal(
            final Map<String, String> values,
            final String field,
            final CsvRowErrorCollector errors
    ) {
        String value = text(values, field);
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            errors.add(field, field, "Must be a valid decimal number");
            return null;
        }
    }

    private LocalDate date(
            final Map<String, String> values,
            final String field,
            final CsvRowErrorCollector errors
    ) {
        String value = text(values, field);
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (RuntimeException ex) {
            errors.add(field, field, "Must be an ISO date, for example 2026-05-19");
            return null;
        }
    }

    private AssetStatus assetStatus(
            final Map<String, String> values,
            final CsvRowErrorCollector errors
    ) {
        String value = text(values, "status");
        if (value == null) {
            return null;
        }
        try {
            final AssetStatus status = AssetStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
            if (status != AssetStatus.AVAILABLE && status != AssetStatus.MAINTENANCE
                    && status != AssetStatus.RETIRED) {
                errors.add("status", "status", "Must be one of AVAILABLE, MAINTENANCE, RETIRED");
            }
            return status;
        } catch (IllegalArgumentException ex) {
            errors.add("status", "status", "Must be one of AVAILABLE, MAINTENANCE, RETIRED");
            return null;
        }
    }
}
