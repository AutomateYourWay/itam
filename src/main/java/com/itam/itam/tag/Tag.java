package com.itam.itam.tag;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

/** Tenant-scoped label used to categorize assets. */
@Entity
@Table(name = "tags")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class Tag extends TenantScopedEntity {

    @Column(nullable = false)
    private String name;

    private String color;

    protected Tag() {
    }

    public Tag(String name, String color) {
        this.name = name;
        this.color = color;
    }

    public String getName() {
        return name;
    }

    public String getColor() {
        return color;
    }

    public void update(String name, String color) {
        this.name = name;
        this.color = color;
    }
}
