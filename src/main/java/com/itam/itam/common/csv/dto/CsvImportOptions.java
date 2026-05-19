package com.itam.itam.common.csv.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.Map;

/** Import mapping from model field names to CSV header names. */
public record CsvImportOptions(@NotEmpty Map<String, String> columns, String delimiter) {

    public char delimiterOrDefault() {
        if (delimiter == null || delimiter.isBlank()) {
            return ',';
        }
        return delimiter.charAt(0);
    }
}
