package com.itam.itam.common.csv;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.apache.commons.csv.CSVPrinter;

/** Model-specific plug-in for generic CSV import/export workflows. */
public interface CsvModelAdapter<T> {

    /** Stable URL segment, for example {@code assets}. */
    String model();

    /** Supported import/export fields for this model. */
    List<CsvField<T>> fields();

    /** Converts already-mapped string cells into a model request object. */
    T parse(long rowNumber, Map<String, String> rawValues, CsvRowErrorCollector errors);

    /**
     * Adds model-specific validation errors that need repository or cross-row
     * checks.
     */
    void validateImport(List<CsvImportCandidate<T>> candidates);

    /**
     * Persists all valid rows. Called only when the complete import has no errors.
     */
    int createAll(List<T> items);

    /** Streams existing rows for export. */
    void writeExport(CSVPrinter printer, List<CsvField<T>> selectedFields) throws IOException;
}
