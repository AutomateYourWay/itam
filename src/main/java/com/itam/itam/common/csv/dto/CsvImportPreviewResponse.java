package com.itam.itam.common.csv.dto;

import java.util.List;

/** Dry-run import result with row previews and all discovered errors. */
public record CsvImportPreviewResponse(
        String model, long totalRows, long validRows, long invalidRows, List<CsvPreviewRow> rows,
        List<CsvImportError> errors
) {}
