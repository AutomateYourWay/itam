package com.itam.itam.common.error;

/** Raised when a requested resource cannot be found in the current scope. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
