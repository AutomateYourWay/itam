package com.itam.itam.common.domain;

import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.common.tenant.TenantIsolationException;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import java.util.UUID;

/** JPA lifecycle guard for tenant-scoped inserts and updates. */
public class TenantScopedEntityListener {

    @PrePersist
    public void prePersist(TenantScopedEntity entity) {
        UUID currentTenantId = TenantContext.requireTenantId();
        UUID entityTenantId = entity.getTenantId();
        if (entityTenantId != null && !entityTenantId.equals(currentTenantId)) {
            throw cannotWrite(entity, entityTenantId, currentTenantId);
        }
        entity.assignTenant(currentTenantId);
    }

    @PreUpdate
    public void preUpdate(TenantScopedEntity entity) {
        UUID currentTenantId = TenantContext.requireTenantId();
        UUID entityTenantId = entity.getTenantId();
        if (!currentTenantId.equals(entityTenantId)) {
            throw cannotWrite(entity, entityTenantId, currentTenantId);
        }
    }

    private TenantIsolationException cannotWrite(
            TenantScopedEntity entity,
            UUID entityTenantId,
            UUID currentTenantId
    ) {
        return new TenantIsolationException(
                "Cannot save " + entity.getClass().getSimpleName() + " for tenant " + entityTenantId
                        + " while current tenant is " + currentTenantId
        );
    }
}
