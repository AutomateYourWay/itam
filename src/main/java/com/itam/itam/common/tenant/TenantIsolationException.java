package com.itam.itam.common.tenant;

/** Raised when a tenant-scoped entity crosses the current tenant boundary. */
public class TenantIsolationException extends RuntimeException {

    public TenantIsolationException(String message) {
        super(message);
    }
}
