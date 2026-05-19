package com.itam.itam.location;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/**
 * Tenant-scoped physical or organizational location for assets and
 * reservations.
 */
@Entity
@Table(name = "locations", uniqueConstraints = @UniqueConstraint(name = "uk_locations_tenant_id", columnNames = {
        "tenant_id", "id"}))
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class Location extends TenantScopedEntity {

    @Column(nullable = false, length = 180)
    private String name;

    @Column(length = 240)
    private String address;

    @Column(length = 120)
    private String city;

    @Column(length = 30)
    private String zip;

    @Column(length = 120)
    private String country;

    private UUID parentLocationId;

    protected Location() {
    }

    public Location(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public String getZip() {
        return zip;
    }

    public String getCountry() {
        return country;
    }

    public UUID getParentLocationId() {
        return parentLocationId;
    }

    public void update(
            String name,
            String address,
            String city,
            String zip,
            String country,
            UUID parentLocationId
    ) {
        this.name = name;
        this.address = address;
        this.city = city;
        this.zip = zip;
        this.country = country;
        this.parentLocationId = parentLocationId;
    }
}
