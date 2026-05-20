package com.itam.itam.common.csv.dto;

/** CSV field metadata returned to clients. */
public record CsvFieldResponse(
        String name, String label, String type, boolean required, boolean importable,
        boolean exportable
) {}
