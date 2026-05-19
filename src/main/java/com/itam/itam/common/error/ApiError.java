package com.itam.itam.common.error;

import java.time.Instant;
import java.util.Map;

/** Standard JSON error response returned by REST exception handlers. */
public record ApiError(
        Instant timestamp, int status, String error, String message, Map<String, String> fields
) {

    /** Creates a generic API error without field-level validation details. */
    public static ApiError of(int status, String error, String message) {
        return new ApiError(Instant.now(), status, error, message, Map.of());
    }

    /** Creates an API error that includes field-level validation messages. */
    public static ApiError validation(
            int status,
            String error,
            String message,
            Map<String, String> fields
    ) {
        return new ApiError(Instant.now(), status, error, message, fields);
    }
}
