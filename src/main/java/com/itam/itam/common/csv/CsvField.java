package com.itam.itam.common.csv;

import com.itam.itam.common.csv.dto.CsvFieldResponse;
import java.util.function.Function;

/** Defines one import/exportable CSV field for a registered model. */
public record CsvField<T>(
        String name, String label, String type, boolean required, boolean importable,
        boolean exportable, Function<T, Object> exporter
) {

    /** Public metadata used by clients to build mapping and column selectors. */
    public CsvFieldResponse toResponse() {
        return new CsvFieldResponse(name, label, type, required, importable, exportable);
    }
}
