package com.itam.itam.common.domain;

import com.itam.itam.common.tenant.TenantContext;
import java.util.UUID;
import java.util.function.Supplier;

/** Supplies the tenant id used by Hibernate's auto-enabled tenant filter. */
public class CurrentTenantIdResolver implements Supplier<UUID> {

    @Override
    public UUID get() {
        return TenantContext.requireTenantId();
    }
}
