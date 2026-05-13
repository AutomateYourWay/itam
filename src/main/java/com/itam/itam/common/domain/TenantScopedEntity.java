package com.itam.itam.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import java.util.UUID;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

/** Base entity for records that belong to exactly one tenant. */
@MappedSuperclass
@EntityListeners(TenantScopedEntityListener.class)
@FilterDef(
    name = TenantScopedEntity.TENANT_FILTER,
    parameters =
        @ParamDef(
            name = TenantScopedEntity.TENANT_ID_PARAMETER,
            type = UUID.class,
            resolver = CurrentTenantIdResolver.class),
    autoEnabled = true,
    applyToLoadByKey = true)
@Filter(
    name = TenantScopedEntity.TENANT_FILTER,
    condition = "tenant_id = :" + TenantScopedEntity.TENANT_ID_PARAMETER)
public abstract class TenantScopedEntity extends BaseEntity {

  public static final String TENANT_FILTER = "currentTenant";
  public static final String TENANT_ID_PARAMETER = "tenantId";

  @Column(nullable = false, updatable = false)
  private UUID tenantId;

  public UUID getTenantId() {
    return tenantId;
  }

  protected void setTenantId(UUID tenantId) {
    this.tenantId = tenantId;
  }

  /** Assigns the owning tenant when Hibernate persists a tenant-scoped entity. */
  public void assignTenant(UUID tenantId) {
    this.tenantId = tenantId;
  }
}
