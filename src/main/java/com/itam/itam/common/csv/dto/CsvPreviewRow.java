package com.itam.itam.common.csv.dto;

import java.util.List;
import java.util.Map;

/** Preview of one mapped CSV row. */
public record CsvPreviewRow(
        long rowNumber, boolean valid, Map<String, Object> values, List<CsvImportError> errors
) {}
