package com.itam.itam.common.csv;

import com.itam.itam.common.csv.dto.CsvImportError;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Parsed CSV row plus validation errors accumulated before commit. */
public final class CsvImportCandidate<T> {

    private final long rowNumber;
    private final Map<String, Object> values;
    private final T item;
    private final List<CsvImportError> errors;

    public CsvImportCandidate(
            final long rowNumber,
            final Map<String, Object> values,
            final T item,
            final List<CsvImportError> errors
    ) {
        this.rowNumber = rowNumber;
        this.values = values;
        this.item = item;
        this.errors = new ArrayList<>(errors);
    }

    public long rowNumber() {
        return rowNumber;
    }

    public Map<String, Object> values() {
        return values;
    }

    public T item() {
        return item;
    }

    public List<CsvImportError> errors() {
        return errors;
    }

    public boolean valid() {
        return errors.isEmpty() && item != null;
    }

    public void addError(final String field, final String column, final String message) {
        errors.add(new CsvImportError(rowNumber, field, column, message));
    }
}
