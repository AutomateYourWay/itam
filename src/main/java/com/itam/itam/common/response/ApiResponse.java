package com.itam.itam.common.response;

import java.time.Instant;

/** Standard API envelope for successful and error responses. */
public record ApiResponse<T>(boolean success, String message, T data, Instant timestamp) {

    private static final String STATUS_OK = "OK";

    /** Wraps a successful payload. */
    public static <T> ApiResponse<T> success(final T data) {
        return new ApiResponse<>(true, STATUS_OK, data, Instant.now());
    }

    /** Wraps an error message without a payload. */
    public static ApiResponse<Void> error(final String message) {
        return new ApiResponse<>(false, message, null, Instant.now());
    }

    /** Wraps an error message with structured details. */
    public static <T> ApiResponse<T> error(final String message, final T data) {
        return new ApiResponse<>(false, message, data, Instant.now());
    }
}
