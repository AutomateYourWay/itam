package com.itam.itam.user;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/**
 * Tenant-scoped person account that can receive assets and use the ITAM system.
 */
@Entity(name = "AppUser")
@Table(name = "users")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class User extends TenantScopedEntity {

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    private String identificationNumber;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    private String location;

    private String phoneNumber;

    @Column(nullable = false)
    private String passwordHash;

    private String city;

    private String state;

    private String zipcode;

    private String country;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status;

    private String department;

    private UUID teamId;

    private UUID managerId;

    private String timeZone;

    private LocalDate offboardingDate;

    private String description;

    private boolean mfaEnabled;

    @Column(columnDefinition = "TEXT")
    private String mfaSecret;

    @Column(columnDefinition = "TEXT")
    private String recoveryCodes;

    protected User() {
    }

    /**
     * Creates a user with required identity, access, credential, and lifecycle
     * fields.
     */
    public User(
            String firstName,
            String lastName,
            String email,
            UserRole role,
            String passwordHash,
            UserStatus status
    ) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.role = role;
        this.passwordHash = passwordHash;
        this.status = status;
    }

    /**
     * Creates a user with required identity, access, credential, and lifecycle
     * fields.
     */
    public User(
            UUID tenantId,
            String firstName,
            String lastName,
            String email,
            UserRole role,
            String passwordHash,
            UserStatus status
    ) {
        this(firstName, lastName, email, role, passwordHash, status);
        assignTenant(tenantId);
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getIdentificationNumber() {
        return identificationNumber;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public String getLocation() {
        return location;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getPasswordHash() {
        return passwordHash;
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

    public UserStatus getStatus() {
        return status;
    }

    public String getDepartment() {
        return department;
    }

    public UUID getTeamId() {
        return teamId;
    }

    public UUID getManagerId() {
        return managerId;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public LocalDate getOffboardingDate() {
        return offboardingDate;
    }

    public String getDescription() {
        return description;
    }

    public boolean isMfaEnabled() {
        return mfaEnabled;
    }

    public String getMfaSecret() {
        return mfaSecret;
    }

    public String getRecoveryCodes() {
        return recoveryCodes;
    }

    public void enableMfa(String secret, String recoveryCodes) {
        this.mfaEnabled = true;
        this.mfaSecret = secret;
        this.recoveryCodes = recoveryCodes;
    }

    public void stageMfaSecret(String secret) {
        this.mfaSecret = secret;
    }

    public void disableMfa() {
        this.mfaEnabled = false;
        this.mfaSecret = null;
        this.recoveryCodes = null;
    }

    /** Applies editable user profile, organizational, and credential fields. */
    public void update(
            String firstName,
            String lastName,
            String identificationNumber,
            String email,
            UserRole role,
            String location,
            String phoneNumber,
            String passwordHash,
            String city,
            String state,
            String zipcode,
            String country,
            UserStatus status,
            String department,
            UUID teamId,
            UUID managerId,
            String timeZone,
            LocalDate offboardingDate,
            String description
    ) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.identificationNumber = identificationNumber;
        this.email = email;
        this.role = role;
        this.location = location;
        this.phoneNumber = phoneNumber;
        this.passwordHash = passwordHash;
        this.city = city;
        this.state = state;
        this.zipcode = zipcode;
        this.country = country;
        this.status = status;
        this.department = department;
        this.teamId = teamId;
        this.managerId = managerId;
        this.timeZone = timeZone;
        this.offboardingDate = offboardingDate;
        this.description = description;
    }
}
