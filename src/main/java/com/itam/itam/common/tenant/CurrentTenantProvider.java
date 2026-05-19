package com.itam.itam.common.tenant;

import com.itam.itam.tenant.Tenant;
import java.util.UUID;

/** Resolves the tenant that should scope the current request or operation. */
public interface CurrentTenantProvider {

    /** Returns the current tenant UUID or fails when no tenant is available. */
    UUID requireTenantId();

    /** Returns the current tenant entity or fails when no tenant is available. */
    Tenant requireTenant();
}
