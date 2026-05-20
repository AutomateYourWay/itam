package com.itam.itam.common.csv.dto;

import java.util.List;
import java.util.UUID;

/** Result of a CSV commit attempt. */
public record CsvCommitResponse(
        UUID importId, String model, long totalRows, long createdRows, long invalidRows,
        List<CsvImportError> errors
) {}
