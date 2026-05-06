package com.itam.itam.common.tenant;

import java.util.Optional;
import java.util.UUID;

/** Thread-local holder for the tenant associated with the current request. */
public final class TenantContext {

  private static final ThreadLocal<UUID> CURRENT_TENANT = new ThreadLocal<>();

  private TenantContext() {}

  /** Stores the tenant UUID for the current request thread. */
  public static void setTenantId(UUID tenantId) {
    CURRENT_TENANT.set(tenantId);
  }

  /** Returns the current tenant UUID when one has been resolved. */
  public static Optional<UUID> getTenantId() {
    return Optional.ofNullable(CURRENT_TENANT.get());
  }

  /** Returns the current tenant UUID or throws when the request is not tenant-scoped. */
  public static UUID requireTenantId() {
    return getTenantId()
        .orElseThrow(() -> new TenantRequiredException("X-Tenant-Id header is required"));
  }

  /** Clears tenant data from the current request thread. */
  public static void clear() {
    CURRENT_TENANT.remove();
  }
}
