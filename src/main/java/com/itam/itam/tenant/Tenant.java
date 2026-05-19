package com.itam.itam.tenant;

import com.itam.itam.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Tenant and company profile record for an organization using the ITAM SaaS.
 */
@Entity
@Table(name = "tenants")
public class Tenant extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String subdomain;

    @Column(nullable = false)
    private int overdueEscalationDays = 3;

    private String subscriptionId;

    private String legalName;

    private String registrationNumber;

    private String email;

    private String phoneNumber;

    private String website;

    private String city;

    private String state;

    private String zipcode;

    private String country;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TenantStatus status;

    private String description;

    protected Tenant() {
    }

    /** Creates a tenant with the required identity and lifecycle fields. */
    public Tenant(String name, String subdomain, String subscriptionId, TenantStatus status) {
        this.name = name;
        this.subdomain = subdomain;
        this.subscriptionId = subscriptionId;
        this.status = status;
    }

    public String getName() {
        return name;
    }

    public String getSubdomain() {
        return subdomain;
    }

    public String getSubscriptionId() {
        return subscriptionId;
    }

    public int getOverdueEscalationDays() {
        return overdueEscalationDays;
    }

    public String getLegalName() {
        return legalName;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getWebsite() {
        return website;
    }

    public String getCity() {
        return city;
    }

    public String getState() {
        return state;
    }

    public String getZipcode() {
        return zipcode;
    }

    public String getCountry() {
        return country;
    }

    public TenantStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    /** Applies editable tenant and company profile fields. */
    public void update(
            String name,
            String subdomain,
            Integer overdueEscalationDays,
            String subscriptionId,
            String legalName,
            String registrationNumber,
            String email,
            String phoneNumber,
            String website,
            String city,
            String state,
            String zipcode,
            String country,
            TenantStatus status,
            String description
    ) {
        this.name = name;
        this.subdomain = subdomain;
        this.overdueEscalationDays = overdueEscalationDays == null ? 3 : overdueEscalationDays;
        this.subscriptionId = subscriptionId;
        this.legalName = legalName;
        this.registrationNumber = registrationNumber;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.website = website;
        this.city = city;
        this.state = state;
        this.zipcode = zipcode;
        this.country = country;
        this.status = status;
        this.description = description;
    }
}
