package com.itam.itam.common.csv.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** Request body selecting export columns by registered model field name. */
public record CsvExportRequest(@NotEmpty List<String> columns) {}
