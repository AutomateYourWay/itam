package com.itam.itam.common.csv.dto;

/** Validation or parse error tied to one CSV row and model field. */
public record CsvImportError(long rowNumber, String field, String column, String message) {}
