package com.itam.itam.common.csv;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itam.itam.common.csv.dto.CsvCommitResponse;
import com.itam.itam.common.csv.dto.CsvExportRequest;
import com.itam.itam.common.csv.dto.CsvFieldResponse;
import com.itam.itam.common.csv.dto.CsvImportError;
import com.itam.itam.common.csv.dto.CsvImportOptions;
import com.itam.itam.common.csv.dto.CsvImportPreviewResponse;
import com.itam.itam.common.csv.dto.CsvPreviewRow;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.user.UserRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

/** Shared, streaming CSV workflow for every registered import/export model. */
@Service
public class CsvTransferServiceImpl implements CsvTransferService {

    private static final Duration IMPORT_SESSION_TTL = Duration.ofHours(24);
    private static final TypeReference<Map<String, String>> STRING_MAP = new TypeReference<>() {
    };

    private final Map<String, CsvModelAdapter<?>> adapters;
    private final Validator validator;
    private final TransactionTemplate transactionTemplate;
    private final CsvImportSessionRepository sessionRepository;
    private final CsvImportRowRepository rowRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public CsvTransferServiceImpl(
            final List<CsvModelAdapter<?>> adapters,
            final Validator validator,
            final TransactionTemplate transactionTemplate,
            final CsvImportSessionRepository sessionRepository,
            final CsvImportRowRepository rowRepository,
            final UserRepository userRepository,
            final Clock clock
    ) {
        this.adapters = adapters.stream()
                .collect(Collectors.toUnmodifiableMap(CsvModelAdapter::model, Function.identity()));
        this.validator = validator;
        this.transactionTemplate = transactionTemplate;
        this.sessionRepository = sessionRepository;
        this.rowRepository = rowRepository;
        this.userRepository = userRepository;
        this.objectMapper = new ObjectMapper();
        this.clock = clock;
    }

    /** Lists the import/export fields supported for a model. */
    @Override
    public List<CsvFieldResponse> fields(final String model) {
        return adapter(model).fields().stream().map(CsvField::toResponse).toList();
    }

    /** Parses and validates a CSV file without writing data. */
    @Override
    public <T> CsvImportPreviewResponse preview(
            final String model,
            final MultipartFile file,
            final CsvImportOptions options,
            final UUID userId
    ) {
        CsvModelAdapter<T> adapter = adapter(model);
        ensureUserExists(userId);
        List<CsvImportCandidate<T>> candidates = parse(file, options, adapter);
        adapter.validateImport(candidates);
        CsvImportSession session = storeSession(adapter.model(), userId, candidates);
        return toPreview(session.getId(), adapter.model(), candidates);
    }

    /** Validates and atomically creates all rows from a stored preview. */
    @Override
    public <T> CsvCommitResponse commit(
            final String model,
            final UUID importId,
            final UUID userId
    ) {
        CsvModelAdapter<T> adapter = adapter(model);
        ensureUserExists(userId);
        CsvImportSession session = sessionRepository.findById(importId).orElseThrow(
                () -> new ResourceNotFoundException("CSV import not found: " + importId)
        );
        if (!session.getModel().equals(adapter.model())) {
            throw new BadRequestException("CSV import " + importId + " is not for model " + model);
        }
        if (!session.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("CSV import not found: " + importId);
        }
        if (session.getStatus() == CsvImportSessionStatus.COMMITTED) {
            throw new ConflictException("CSV import has already been committed");
        }
        if (Instant.now(clock).isAfter(session.getExpiresAt())) {
            throw new ConflictException("CSV import has expired. Upload the CSV again.");
        }
        List<CsvImportCandidate<T>> candidates = loadCandidates(importId, adapter);
        adapter.validateImport(candidates);
        List<CsvImportCandidate<T>> validCandidates = candidates.stream()
                .filter(CsvImportCandidate::valid).toList();
        List<CsvImportError> errors = candidates.stream().filter(candidate -> !candidate.valid())
                .flatMap(candidate -> candidate.errors().stream()).toList();
        long invalidRows = session.getInvalidRows() + candidates.size() - validCandidates.size();
        List<T> items = validCandidates.stream().map(CsvImportCandidate::item).toList();
        int createdRows = transactionTemplate.execute(status -> {
            session.updateCounts(validCandidates.size(), invalidRows);
            session.markCommitted();
            sessionRepository.save(session);
            int created = adapter.createAll(items);
            rowRepository.deleteAllByImportId(importId);
            return created;
        });
        return new CsvCommitResponse(
                importId,
                adapter.model(),
                session.getTotalRows(),
                createdRows,
                invalidRows,
                errors
        );
    }

    /** Cancels and deletes staged import data owned by the user. */
    @Override
    public void cancel(final String model, final UUID importId, final UUID userId) {
        CsvModelAdapter<?> adapter = adapter(model);
        ensureUserExists(userId);
        CsvImportSession session = sessionRepository.findById(importId).orElseThrow(
                () -> new ResourceNotFoundException("CSV import not found: " + importId)
        );
        if (!session.getModel().equals(adapter.model()) || !session.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("CSV import not found: " + importId);
        }
        deleteSession(session);
    }

    /** Streams a CSV export for the selected model fields. */
    @Override
    public <T> void export(
            final String model,
            final CsvExportRequest request,
            final OutputStream out
    ) {
        final CsvModelAdapter<T> adapter = adapter(model);
        final List<CsvField<T>> fields = selectedExportFields(adapter, request.columns());
        try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
                CSVPrinter printer = CSVFormat.DEFAULT.builder()
                        .setHeader(fields.stream().map(CsvField::label).toArray(String[]::new))
                        .get().print(writer)) {
            transactionTemplate.executeWithoutResult(status -> {
                adapter.writeExport(printer, fields);
            });
        } catch (IOException ex) {
            throw new CsvWriteException(ex);
        }
    }

    private <T> List<CsvImportCandidate<T>> parse(
            final MultipartFile file,
            final CsvImportOptions options,
            final CsvModelAdapter<T> adapter
    ) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("CSV file is required");
        }
        Map<String, CsvField<T>> importFields = adapter.fields().stream()
                .filter(CsvField::importable)
                .collect(Collectors.toMap(CsvField::name, Function.identity()));
        validateMapping(options, importFields);
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true).setTrim(true).setDelimiter(options.delimiterOrDefault())
                .get();
        try (InputStream input = file.getInputStream();
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(input, StandardCharsets.UTF_8)
                );
                CSVParser parser = format.parse(reader)) {
            List<CsvImportCandidate<T>> candidates = new ArrayList<>();
            Map<String, Integer> headers = parser.getHeaderMap();
            ensureHeadersExist(headers, options);
            for (CSVRecord record : parser) {
                candidates.add(parseRecord(record, options, adapter));
            }
            return candidates;
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read CSV file");
        }
    }

    private <T> CsvImportCandidate<T> parseRecord(
            final CSVRecord record,
            final CsvImportOptions options,
            final CsvModelAdapter<T> adapter
    ) {
        Map<String, String> rawValues = new HashMap<>();
        Map<String, Object> previewValues = new LinkedHashMap<>();
        options.columns().forEach((field, column) -> {
            String value = record.isMapped(column) ? record.get(column) : null;
            rawValues.put(field, value);
            previewValues.put(field, blankToNull(value));
        });
        CsvRowErrorCollector errors = new CsvRowErrorCollector(record.getRecordNumber() + 1);
        T item = adapter.parse(record.getRecordNumber() + 1, rawValues, errors);
        if (item != null) {
            for (ConstraintViolation<T> violation : validator.validate(item)) {
                errors.add(
                        violation.getPropertyPath().toString(),
                        options.columns().get(violation.getPropertyPath().toString()),
                        violation.getMessage()
                );
            }
        }
        return new CsvImportCandidate<>(
                record.getRecordNumber() + 1,
                previewValues,
                item,
                errors.errors()
        );
    }

    private <T> CsvImportCandidate<T> parseStoredRow(
            final CsvImportRow row,
            final CsvModelAdapter<T> adapter
    ) {
        Map<String, String> rawValues = readValues(row);
        Map<String, Object> previewValues = new LinkedHashMap<>();
        rawValues.forEach((field, value) -> previewValues.put(field, blankToNull(value)));
        CsvRowErrorCollector errors = new CsvRowErrorCollector(row.getRowNumber());
        T item = adapter.parse(row.getRowNumber(), rawValues, errors);
        if (item != null) {
            for (ConstraintViolation<T> violation : validator.validate(item)) {
                errors.add(violation.getPropertyPath().toString(), null, violation.getMessage());
            }
        }
        return new CsvImportCandidate<>(row.getRowNumber(), previewValues, item, errors.errors());
    }

    private <T> List<CsvImportCandidate<T>> loadCandidates(
            final UUID importId,
            final CsvModelAdapter<T> adapter
    ) {
        return rowRepository.findAllByImportIdOrderByRowNumberAsc(importId).stream()
                .map(row -> parseStoredRow(row, adapter)).toList();
    }

    private <T> CsvImportSession storeSession(
            final String model,
            final UUID userId,
            final List<CsvImportCandidate<T>> candidates
    ) {
        long invalidRows = candidates.stream().filter(candidate -> !candidate.valid()).count();
        CsvImportSession session = new CsvImportSession(
                model,
                userId,
                candidates.size(),
                candidates.size() - invalidRows,
                invalidRows,
                Instant.now(clock).plus(IMPORT_SESSION_TTL)
        );
        return transactionTemplate.execute(status -> {
            deleteActiveUserSessions(model, userId);
            CsvImportSession savedSession = sessionRepository.save(session);
            List<CsvImportRow> rows = candidates.stream().filter(CsvImportCandidate::valid)
                    .map(
                            candidate -> new CsvImportRow(
                                    savedSession.getId(),
                                    candidate.rowNumber(),
                                    writeValues(candidate.values())
                            )
                    ).toList();
            rowRepository.saveAll(rows);
            return savedSession;
        });
    }

    private void deleteActiveUserSessions(final String model, final UUID userId) {
        sessionRepository
                .findAllByModelAndUserIdAndStatus(model, userId, CsvImportSessionStatus.PREVIEWED)
                .forEach(this::deleteSessionRowsAndSession);
    }

    private void deleteSession(final CsvImportSession session) {
        transactionTemplate.executeWithoutResult(status -> deleteSessionRowsAndSession(session));
    }

    private void deleteSessionRowsAndSession(final CsvImportSession session) {
        rowRepository.deleteAllByImportId(session.getId());
        sessionRepository.delete(session);
    }

    private <T> void validateMapping(
            final CsvImportOptions options,
            final Map<String, CsvField<T>> importFields
    ) {
        if (options == null || options.columns() == null || options.columns().isEmpty()) {
            throw new BadRequestException("columns mapping is required");
        }
        List<String> unknownFields = options.columns().keySet().stream()
                .filter(field -> !importFields.containsKey(field)).toList();
        if (!unknownFields.isEmpty()) {
            throw new BadRequestException(
                    "Unknown import fields: " + String.join(", ", unknownFields)
            );
        }
    }

    private void ensureHeadersExist(
            final Map<String, Integer> headers,
            final CsvImportOptions options
    ) {
        List<String> missingColumns = options.columns().values().stream()
                .filter(column -> !headers.containsKey(column)).distinct().toList();
        if (!missingColumns.isEmpty()) {
            throw new BadRequestException(
                    "CSV columns not found: " + String.join(", ", missingColumns)
            );
        }
    }

    private <T> List<CsvField<T>> selectedExportFields(
            final CsvModelAdapter<T> adapter,
            final List<String> columns
    ) {
        Map<String, CsvField<T>> exportFields = adapter.fields().stream()
                .filter(CsvField::exportable).collect(
                        Collectors.toMap(
                                CsvField::name,
                                Function.identity(),
                                (first, second) -> first,
                                LinkedHashMap::new
                        )
                );
        List<String> requested = columns == null || columns.isEmpty()
                ? exportFields.keySet().stream().toList()
                : columns;
        List<String> unknown = requested.stream()
                .filter(column -> !exportFields.containsKey(column)).toList();
        if (!unknown.isEmpty()) {
            throw new BadRequestException("Unknown export fields: " + String.join(", ", unknown));
        }
        return requested.stream().map(exportFields::get).toList();
    }

    private CsvImportPreviewResponse toPreview(
            final UUID importId,
            final String model,
            final List<? extends CsvImportCandidate<?>> candidates
    ) {
        List<CsvPreviewRow> rows = candidates.stream()
                .map(
                        candidate -> new CsvPreviewRow(
                                candidate.rowNumber(),
                                candidate.valid(),
                                candidate.values(),
                                List.copyOf(candidate.errors())
                        )
                ).toList();
        List<CsvImportError> errors = flattenErrors(candidates);
        return new CsvImportPreviewResponse(
                importId,
                model,
                candidates.size(),
                rows.stream().filter(CsvPreviewRow::valid).count(),
                rows.stream().filter(row -> !row.valid()).count(),
                rows,
                errors
        );
    }

    private List<CsvImportError> flattenErrors(
            final List<? extends CsvImportCandidate<?>> candidates
    ) {
        return candidates.stream().flatMap(candidate -> candidate.errors().stream()).toList();
    }

    @SuppressWarnings("unchecked")
    private <T> CsvModelAdapter<T> adapter(final String model) {
        CsvModelAdapter<?> adapter = adapters.get(model);
        if (adapter == null) {
            throw new BadRequestException("Unsupported CSV model: " + model);
        }
        return (CsvModelAdapter<T>) adapter;
    }

    private Object blankToNull(final String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private void ensureUserExists(final UUID userId) {
        if (userId == null) {
            throw new BadRequestException("Authenticated user is required");
        }
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found: " + userId);
        }
    }

    private String writeValues(final Map<String, Object> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException ex) {
            throw new BadRequestException("Unable to store CSV import preview");
        }
    }

    private Map<String, String> readValues(final CsvImportRow row) {
        try {
            Map<String, String> values = objectMapper.readValue(row.getValuesJson(), STRING_MAP);
            return new LinkedHashMap<>(values);
        } catch (JsonProcessingException ex) {
            throw new BadRequestException(
                    "Unable to read stored CSV import row " + row.getRowNumber()
            );
        }
    }

    private static final class CsvWriteException extends RuntimeException {
        private CsvWriteException(final IOException ioException) {
            super(ioException);
        }
    }
}
