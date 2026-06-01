package com.itam.itam.software;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Tenant-local catalog product normalized from discovery or license records.
 */
@Entity
@Table(name = "software_products")
public class SoftwareProduct extends TenantScopedEntity {

    private String publisher;

    @Column(nullable = false)
    private String name;

    private String edition;

    @Column(nullable = false)
    private String normalizedKey;

    protected SoftwareProduct() {
    }

    public SoftwareProduct(
            final String publisher,
            final String name,
            final String edition,
            final String normalizedKey
    ) {
        this.publisher = publisher;
        this.name = name;
        this.edition = edition;
        this.normalizedKey = normalizedKey;
    }

    public String getPublisher() {
        return publisher;
    }

    public String getName() {
        return name;
    }

    public String getEdition() {
        return edition;
    }

    public String getNormalizedKey() {
        return normalizedKey;
    }

    public void update(final String publisher, final String name, final String edition) {
        this.publisher = publisher;
        this.name = name;
        this.edition = edition;
        this.normalizedKey = SoftwareProductNormalizer.normalizedKey(publisher, name, edition);
    }
}
