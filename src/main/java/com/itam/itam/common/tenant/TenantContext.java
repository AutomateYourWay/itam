package com.itam.itam.common.tenant;

import com.itam.itam.tenant.Tenant;
import java.util.Optional;
import java.util.UUID;

/** Thread-local holder for the tenant associated with the current request. */
public final class TenantContext {

    private static final ThreadLocal<Tenant> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {
    }

    /** Stores the tenant for the current request thread. */
    public static void setTenant(Tenant tenant) {
        CURRENT_TENANT.set(tenant);
    }

    /** Returns the current tenant when one has been resolved. */
    public static Optional<Tenant> getTenant() {
        return Optional.ofNullable(CURRENT_TENANT.get());
    }

    /**
     * Returns the current tenant or throws when the request is not tenant-scoped.
     */
    public static Tenant requireTenant() {
        return getTenant()
                .orElseThrow(() -> new TenantRequiredException("X-Tenant-Id header is required"));
    }

    /** Returns the current tenant UUID when one has been resolved. */
    public static Optional<UUID> getTenantId() {
        return getTenant().map(Tenant::getId);
    }

    /**
     * Returns the current tenant UUID or throws when the request is not
     * tenant-scoped.
     */
    public static UUID requireTenantId() {
        return getTenantId()
                .orElseThrow(() -> new TenantRequiredException("X-Tenant-Id header is required"));
    }

    /** Clears tenant data from the current request thread. */
    public static void clear() {
        CURRENT_TENANT.remove();
    }
}
