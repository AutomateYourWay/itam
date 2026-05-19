package com.itam.itam.common.tenant;

import com.itam.itam.tenant.Tenant;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Current tenant provider backed by the request-scoped {@link TenantContext}.
 */
@Component("currentTenantProvider")
public class TenantContextCurrentTenantProvider implements CurrentTenantProvider {

    /** Returns the tenant captured from the current request. */
    @Override
    public UUID requireTenantId() {
        return TenantContext.requireTenantId();
    }

    /** Returns the tenant captured from the current request. */
    @Override
    public Tenant requireTenant() {
        return TenantContext.requireTenant();
    }
}
