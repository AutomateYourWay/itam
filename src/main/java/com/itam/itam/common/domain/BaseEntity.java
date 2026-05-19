package com.itam.itam.common.domain;

import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.common.tenant.TenantIsolationException;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import java.time.Instant;
import java.util.UUID;

/** Base JPA entity with a generated UUID primary key and audit timestamps. */
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public UUID getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /** Sets creation and update timestamps before a row is inserted. */
    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        applyCurrentTenant();
    }

    /** Refreshes the update timestamp before a row is updated. */
    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
        verifyCurrentTenant();
    }

    private void applyCurrentTenant() {
        if (this instanceof TenantScopedEntity tenantScopedEntity) {
            UUID currentTenantId = TenantContext.requireTenantId();
            UUID entityTenantId = tenantScopedEntity.getTenantId();
            if (entityTenantId != null && !entityTenantId.equals(currentTenantId)) {
                throw cannotWriteTenantScopedEntity(
                        tenantScopedEntity,
                        entityTenantId,
                        currentTenantId
                );
            }
            tenantScopedEntity.assignTenant(currentTenantId);
        }
    }

    private void verifyCurrentTenant() {
        if (this instanceof TenantScopedEntity tenantScopedEntity) {
            UUID currentTenantId = TenantContext.requireTenantId();
            UUID entityTenantId = tenantScopedEntity.getTenantId();
            if (!currentTenantId.equals(entityTenantId)) {
                throw cannotWriteTenantScopedEntity(
                        tenantScopedEntity,
                        entityTenantId,
                        currentTenantId
                );
            }
        }
    }

    private TenantIsolationException cannotWriteTenantScopedEntity(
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
