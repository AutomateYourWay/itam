package com.itam.itam.common.error;

/**
 * Raised when a request conflicts with an existing resource or uniqueness rule.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
