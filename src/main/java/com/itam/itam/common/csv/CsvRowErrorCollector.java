package com.itam.itam.common.csv;

import com.itam.itam.common.csv.dto.CsvImportError;
import java.util.ArrayList;
import java.util.List;

/**
 * Helper for collecting row-level parse errors without throwing on first
 * failure.
 */
public final class CsvRowErrorCollector {

    private final long rowNumber;
    private final List<CsvImportError> errors = new ArrayList<>();

    public CsvRowErrorCollector(final long rowNumber) {
        this.rowNumber = rowNumber;
    }

    public void add(final String field, final String column, final String message) {
        errors.add(new CsvImportError(rowNumber, field, column, message));
    }

    public List<CsvImportError> errors() {
        return errors;
    }
}
