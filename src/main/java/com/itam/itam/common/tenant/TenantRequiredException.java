package com.itam.itam.common.tenant;

/** Raised when a tenant-scoped operation runs without a current tenant. */
public class TenantRequiredException extends RuntimeException {

    public TenantRequiredException(String message) {
        super(message);
    }
}
