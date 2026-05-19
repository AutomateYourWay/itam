package com.itam.itam.common.csv;

import com.itam.itam.common.csv.dto.CsvCommitResponse;
import com.itam.itam.common.csv.dto.CsvExportRequest;
import com.itam.itam.common.csv.dto.CsvFieldResponse;
import com.itam.itam.common.csv.dto.CsvImportError;
import com.itam.itam.common.csv.dto.CsvImportOptions;
import com.itam.itam.common.csv.dto.CsvImportPreviewResponse;
import com.itam.itam.common.csv.dto.CsvPreviewRow;
import com.itam.itam.common.error.BadRequestException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
public class CsvTransferService {

    private final Map<String, CsvModelAdapter<?>> adapters;
    private final Validator validator;
    private final TransactionTemplate transactionTemplate;

    public CsvTransferService(
            final List<CsvModelAdapter<?>> adapters,
            final Validator validator,
            final TransactionTemplate transactionTemplate
    ) {
        this.adapters = adapters.stream()
                .collect(Collectors.toUnmodifiableMap(CsvModelAdapter::model, Function.identity()));
        this.validator = validator;
        this.transactionTemplate = transactionTemplate;
    }

    /** Lists the import/export fields supported for a model. */
    public List<CsvFieldResponse> fields(final String model) {
        return adapter(model).fields().stream().map(CsvField::toResponse).toList();
    }

    /** Parses and validates a CSV file without writing data. */
    public <T> CsvImportPreviewResponse preview(
            final String model,
            final MultipartFile file,
            final CsvImportOptions options
    ) {
        CsvModelAdapter<T> adapter = adapter(model);
        List<CsvImportCandidate<T>> candidates = parse(file, options, adapter);
        adapter.validateImport(candidates);
        return toPreview(adapter.model(), candidates);
    }

    /** Parses, validates, and atomically creates all rows if no errors exist. */
    public <T> CsvCommitResponse commit(
            final String model,
            final MultipartFile file,
            final CsvImportOptions options
    ) {
        CsvModelAdapter<T> adapter = adapter(model);
        List<CsvImportCandidate<T>> candidates = parse(file, options, adapter);
        adapter.validateImport(candidates);
        List<CsvImportError> errors = flattenErrors(candidates);
        if (!errors.isEmpty()) {
            long invalidRows = candidates.stream().filter(candidate -> !candidate.valid()).count();
            return new CsvCommitResponse(
                    adapter.model(),
                    candidates.size(),
                    0,
                    invalidRows,
                    errors
            );
        }
        List<T> items = candidates.stream().map(CsvImportCandidate::item).toList();
        int createdRows = transactionTemplate.execute(status -> adapter.createAll(items));
        return new CsvCommitResponse(adapter.model(), candidates.size(), createdRows, 0, List.of());
    }

    /** Streams a CSV export for the selected model fields. */
    public <T> void export(
            final String model,
            final CsvExportRequest request,
            final OutputStream out
    ) throws IOException {
        CsvModelAdapter<T> adapter = adapter(model);
        List<CsvField<T>> fields = selectedExportFields(adapter, request.columns());
        try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
                CSVPrinter printer = CSVFormat.DEFAULT.builder()
                        .setHeader(fields.stream().map(CsvField::label).toArray(String[]::new))
                        .get().print(writer)) {
            transactionTemplate.executeWithoutResult(status -> {
                try {
                    adapter.writeExport(printer, fields);
                } catch (IOException ex) {
                    throw new CsvWriteException(ex);
                }
            });
        } catch (CsvWriteException ex) {
            throw ex.ioException;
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
                .filter(CsvField::exportable)
                .collect(Collectors.toMap(CsvField::name, Function.identity()));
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

    private static final class CsvWriteException extends RuntimeException {
        private final IOException ioException;

        private CsvWriteException(final IOException ioException) {
            super(ioException);
            this.ioException = ioException;
        }
    }
}
