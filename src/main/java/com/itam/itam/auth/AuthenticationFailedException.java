package com.itam.itam.auth;

/** Raised when credentials or bearer tokens cannot be authenticated. */
public class AuthenticationFailedException extends RuntimeException {

    public AuthenticationFailedException(final String message) {
        super(message);
    }
}
