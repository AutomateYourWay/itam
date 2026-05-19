package com.itam.itam.common.error;

/**
 * Raised when a request is syntactically valid but has invalid business input.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
