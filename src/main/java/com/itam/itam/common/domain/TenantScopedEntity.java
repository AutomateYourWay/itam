package com.itam.itam.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

/** Base entity for records that belong to exactly one tenant. */
@MappedSuperclass
public abstract class TenantScopedEntity extends BaseEntity {

  @Column(nullable = false, updatable = false)
  private UUID tenantId;

  public UUID getTenantId() {
    return tenantId;
  }

  protected void setTenantId(UUID tenantId) {
    this.tenantId = tenantId;
  }
}
