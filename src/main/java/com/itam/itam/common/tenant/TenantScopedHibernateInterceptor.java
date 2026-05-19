package com.itam.itam.common.tenant;

import com.itam.itam.common.domain.TenantScopedEntity;
import java.util.UUID;
import org.hibernate.Interceptor;
import org.hibernate.type.Type;
import org.springframework.stereotype.Component;

/**
 * Enforces tenant ownership when Hibernate loads or saves tenant-scoped
 * entities.
 */
@Component
public class TenantScopedHibernateInterceptor implements Interceptor {

    private static final String TENANT_ID_PROPERTY = "tenantId";

    @Override
    public boolean onLoad(
            Object entity,
            Object id,
            Object[] state,
            String[] propertyNames,
            Type[] types
    ) {
        if (entity instanceof TenantScopedEntity) {
            verifyTenant(getTenantState(state, propertyNames), entity);
        }
        return false;
    }

    @Override
    public boolean onSave(
            Object entity,
            Object id,
            Object[] state,
            String[] propertyNames,
            Type[] types
    ) {
        return assignTenant(entity, state, propertyNames);
    }

    @Override
    public boolean onPersist(
            Object entity,
            Object id,
            Object[] state,
            String[] propertyNames,
            Type[] types
    ) {
        return assignTenant(entity, state, propertyNames);
    }

    @Override
    public void onInsert(
            Object entity,
            Object id,
            Object[] state,
            String[] propertyNames,
            Type[] types
    ) {
        assignTenant(entity, state, propertyNames);
    }

    @Override
    public void onUpdate(
            Object entity,
            Object id,
            Object[] state,
            String[] propertyNames,
            Type[] types
    ) {
        if (entity instanceof TenantScopedEntity tenantScopedEntity) {
            verifyTenant(tenantScopedEntity.getTenantId(), entity);
        }
    }

    @Override
    public boolean onFlushDirty(
            Object entity,
            Object id,
            Object[] currentState,
            Object[] previousState,
            String[] propertyNames,
            Type[] types
    ) {
        if (entity instanceof TenantScopedEntity tenantScopedEntity) {
            verifyTenant(tenantScopedEntity.getTenantId(), entity);
        }
        return false;
    }

    private boolean assignTenant(Object entity, Object[] state, String[] propertyNames) {
        if (!(entity instanceof TenantScopedEntity tenantScopedEntity)) {
            return false;
        }

        UUID currentTenantId = TenantContext.requireTenantId();
        UUID entityTenantId = tenantScopedEntity.getTenantId();
        if (entityTenantId != null && !entityTenantId.equals(currentTenantId)) {
            throw new TenantIsolationException(
                    "Cannot save " + entity.getClass().getSimpleName() + " for tenant "
                            + entityTenantId + " while current tenant is " + currentTenantId
            );
        }

        tenantScopedEntity.assignTenant(currentTenantId);
        setTenantState(state, propertyNames, currentTenantId);
        return true;
    }

    private void verifyTenant(UUID entityTenantId, Object entity) {
        UUID currentTenantId = TenantContext.requireTenantId();
        if (!currentTenantId.equals(entityTenantId)) {
            throw new TenantIsolationException(
                    "Loaded " + entity.getClass().getSimpleName() + " for tenant " + entityTenantId
                            + " while current tenant is " + currentTenantId
            );
        }
    }

    private void setTenantState(Object[] state, String[] propertyNames, UUID tenantId) {
        for (int i = 0; i < propertyNames.length; i++) {
            if (TENANT_ID_PROPERTY.equals(propertyNames[i])) {
                state[i] = tenantId;
                return;
            }
        }
    }

    private UUID getTenantState(Object[] state, String[] propertyNames) {
        for (int i = 0; i < propertyNames.length; i++) {
            if (TENANT_ID_PROPERTY.equals(propertyNames[i])) {
                return (UUID) state[i];
            }
        }
        return null;
    }
}
