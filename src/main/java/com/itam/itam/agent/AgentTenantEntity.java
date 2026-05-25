package com.itam.itam.agent;

import com.itam.itam.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

/**
 * Base entity for agent records that are tenant-scoped without Hibernate
 * filters.
 */
@MappedSuperclass
abstract class AgentTenantEntity extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID tenantId;

    public UUID getTenantId() {
        return tenantId;
    }

    protected void assignTenant(UUID tenantId) {
        this.tenantId = tenantId;
    }
}
