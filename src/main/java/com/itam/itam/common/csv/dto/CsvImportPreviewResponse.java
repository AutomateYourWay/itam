package com.itam.itam.common.csv.dto;

import java.util.List;
import java.util.UUID;

/** Dry-run import result with row previews and all discovered errors. */
public record CsvImportPreviewResponse(
        UUID importId, String model, long totalRows, long validRows, long invalidRows,
        List<CsvPreviewRow> rows, List<CsvImportError> errors
) {}
