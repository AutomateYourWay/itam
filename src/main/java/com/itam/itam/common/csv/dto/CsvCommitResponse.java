package com.itam.itam.common.csv.dto;

import java.util.List;

/** Result of a CSV commit attempt. */
public record CsvCommitResponse(
        String model, long totalRows, long createdRows, long invalidRows,
        List<CsvImportError> errors
) {}
