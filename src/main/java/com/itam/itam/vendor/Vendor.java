package com.itam.itam.vendor;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/** Tenant-scoped supplier/manufacturer used by assets. */
@Entity
@Table(name = "vendors")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class Vendor extends TenantScopedEntity {

    @Column(nullable = false, length = 180)
    private String name;

    private String website;

    private String contactEmail;

    private String contactPhone;

    protected Vendor() {
    }

    public Vendor(final String name) {
        this.name = name;
    }

    public Vendor(final UUID tenantId, final String name) {
        this(name);
        assignTenant(tenantId);
    }

    public String getName() {
        return name;
    }

    public String getWebsite() {
        return website;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void update(
            final String name,
            final String website,
            final String contactEmail,
            final String contactPhone
    ) {
        this.name = name;
        this.website = website;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
    }
}
