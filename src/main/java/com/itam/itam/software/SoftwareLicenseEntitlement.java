package com.itam.itam.software;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Purchased right-to-use record for a tenant software product. */
@Entity
@Table(name = "software_license_entitlements")
public class SoftwareLicenseEntitlement extends TenantScopedEntity {

    @Column(nullable = false)
    private UUID productId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LicenseMetric licenseMetric;

    @Column(nullable = false)
    private Integer quantity;

    private String contractNumber;

    private LocalDate startsOn;

    private LocalDate expiresOn;

    private LocalDate renewalNoticeOn;

    private BigDecimal costAmount;

    private String costCurrency;

    private String owner;

    private String notes;

    protected SoftwareLicenseEntitlement() {
    }

    public SoftwareLicenseEntitlement(
            final UUID productId,
            final LicenseMetric licenseMetric,
            final Integer quantity
    ) {
        this.productId = productId;
        this.licenseMetric = licenseMetric;
        this.quantity = quantity;
    }

    public UUID getProductId() {
        return productId;
    }

    public LicenseMetric getLicenseMetric() {
        return licenseMetric;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public String getContractNumber() {
        return contractNumber;
    }

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public LocalDate getRenewalNoticeOn() {
        return renewalNoticeOn;
    }

    public BigDecimal getCostAmount() {
        return costAmount;
    }

    public String getCostCurrency() {
        return costCurrency;
    }

    public String getOwner() {
        return owner;
    }

    public String getNotes() {
        return notes;
    }

    public void update(
            final UUID productId,
            final LicenseMetric licenseMetric,
            final Integer quantity,
            final String contractNumber,
            final LocalDate startsOn,
            final LocalDate expiresOn,
            final LocalDate renewalNoticeOn,
            final BigDecimal costAmount,
            final String costCurrency,
            final String owner,
            final String notes
    ) {
        this.productId = productId;
        this.licenseMetric = licenseMetric;
        this.quantity = quantity;
        this.contractNumber = contractNumber;
        this.startsOn = startsOn;
        this.expiresOn = expiresOn;
        this.renewalNoticeOn = renewalNoticeOn;
        this.costAmount = costAmount;
        this.costCurrency = costCurrency;
        this.owner = owner;
        this.notes = notes;
    }
}
