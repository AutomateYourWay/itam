package com.itam.itam.asset;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/** Tenant-scoped IT asset tracked in inventory and assignment workflows. */
@Entity
@Table(name = "assets")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class Asset extends TenantScopedEntity {

    @Column(nullable = false)
    private String name;

    private String seqsNum;

    private UUID locationId;

    private UUID checkedOutToId;

    private Instant checkoutFrom;

    private Instant checkoutUntil;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssetStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssetType assetType = AssetType.MANUAL;

    private String ain;

    private String description;

    private String manufacturer;

    private String biosSerialNumber;

    private BigDecimal purchasePrice;

    private BigDecimal salvageValue;

    private LocalDate purchasedOn;

    private UUID vendorId;

    private UUID agentDeviceId;

    private String discoveredHostname;

    private String discoveredOsName;

    private String discoveredOsVersion;

    private String discoveredArch;

    private String hardwareModel;

    private String diskEncryptionStatus;

    private String firewallStatus;

    private Instant agentLastSeenAt;

    private Instant agentLastInventoryAt;

    protected Asset() {
    }

    /** Creates an asset with the required name and lifecycle status. */
    public Asset(String name, AssetStatus status) {
        this.name = name;
        this.status = status;
    }

    /** Creates an asset with the required tenant, name, and lifecycle status. */
    public Asset(UUID tenantId, String name, AssetStatus status) {
        this(name, status);
        assignTenant(tenantId);
    }

    public String getName() {
        return name;
    }

    public String getSeqsNum() {
        return seqsNum;
    }

    public UUID getLocationId() {
        return locationId;
    }

    public UUID getCheckedOutToId() {
        return checkedOutToId;
    }

    public Instant getCheckoutFrom() {
        return checkoutFrom;
    }

    public Instant getCheckoutUntil() {
        return checkoutUntil;
    }

    public AssetStatus getStatus() {
        return status;
    }

    public AssetType getAssetType() {
        return assetType;
    }

    public String getAin() {
        return ain;
    }

    public String getDescription() {
        return description;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public String getBiosSerialNumber() {
        return biosSerialNumber;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public BigDecimal getSalvageValue() {
        return salvageValue;
    }

    public LocalDate getPurchasedOn() {
        return purchasedOn;
    }

    public UUID getVendorId() {
        return vendorId;
    }

    public UUID getAgentDeviceId() {
        return agentDeviceId;
    }

    public String getDiscoveredHostname() {
        return discoveredHostname;
    }

    public String getDiscoveredOsName() {
        return discoveredOsName;
    }

    public String getDiscoveredOsVersion() {
        return discoveredOsVersion;
    }

    public String getDiscoveredArch() {
        return discoveredArch;
    }

    public String getHardwareModel() {
        return hardwareModel;
    }

    public String getDiskEncryptionStatus() {
        return diskEncryptionStatus;
    }

    public String getFirewallStatus() {
        return firewallStatus;
    }

    public Instant getAgentLastSeenAt() {
        return agentLastSeenAt;
    }

    public Instant getAgentLastInventoryAt() {
        return agentLastInventoryAt;
    }

    /**
     * Applies editable asset inventory, assignment, finance, and reference fields.
     */
    public void update(
            String name,
            String seqsNum,
            UUID locationId,
            AssetStatus status,
            String ain,
            String description,
            String manufacturer,
            String biosSerialNumber,
            BigDecimal purchasePrice,
            BigDecimal salvageValue,
            LocalDate purchasedOn,
            UUID vendorId
    ) {
        this.name = name;
        this.seqsNum = seqsNum;
        this.locationId = locationId;
        this.status = status;
        this.ain = ain;
        this.description = description;
        this.manufacturer = manufacturer;
        this.biosSerialNumber = biosSerialNumber;
        this.purchasePrice = purchasePrice;
        this.salvageValue = salvageValue;
        this.purchasedOn = purchasedOn;
        this.vendorId = vendorId;
    }

    /** Links this asset to a discovered endpoint device. */
    public void linkAgentDevice(UUID agentDeviceId, Instant enrolledAt) {
        this.agentDeviceId = agentDeviceId;
        this.agentLastSeenAt = enrolledAt;
        this.assetType = AssetType.DISCOVERED;
    }

    /** Applies endpoint discovery summary fields collected by the agent. */
    public void updateAgentDiscovery(
            String hostname,
            String osName,
            String osVersion,
            String arch,
            String model,
            String manufacturer,
            String serialNumber,
            String diskEncryptionStatus,
            String firewallStatus,
            Instant lastInventoryAt
    ) {
        this.discoveredHostname = hostname;
        this.discoveredOsName = osName;
        this.discoveredOsVersion = osVersion;
        this.discoveredArch = arch;
        this.hardwareModel = model;
        this.manufacturer = manufacturer;
        if (serialNumber != null && !serialNumber.isBlank()
                && !"redacted".equalsIgnoreCase(serialNumber)) {
            this.biosSerialNumber = serialNumber;
        }
        this.diskEncryptionStatus = diskEncryptionStatus;
        this.firewallStatus = firewallStatus;
        this.agentLastInventoryAt = lastInventoryAt;
        this.agentLastSeenAt = lastInventoryAt;
    }

    /** Assigns a detected or manually selected vendor. */
    public void updateVendor(UUID vendorId) {
        this.vendorId = vendorId;
    }

    /**
     * Updates the endpoint liveness timestamp without changing inventory fields.
     */
    public void updateAgentLastSeenAt(Instant lastSeenAt) {
        this.agentLastSeenAt = lastSeenAt;
    }

    /**
     * Moves this asset into checked-out state with the supplied recipient and
     * checkout window.
     */
    public void checkout(
            UUID checkedOutToId,
            UUID locationId,
            Instant checkoutFrom,
            Instant checkoutUntil
    ) {
        AssetStateMachine.requireCanCheckout(status);
        this.checkedOutToId = checkedOutToId;
        this.locationId = locationId;
        this.checkoutFrom = checkoutFrom;
        this.checkoutUntil = checkoutUntil;
        this.status = AssetStatus.CHECKED_OUT;
    }

    /**
     * Ensures this asset may accept a reservation without mutating its lifecycle
     * state.
     */
    public void ensureCanReserve() {
        AssetStateMachine.requireCanReserve(status);
    }

    /** Returns this asset from checkout and clears checkout metadata. */
    public void checkin(UUID returnLocationId, CheckoutCondition condition) {
        AssetStateMachine.requireCanCheckin(status);
        locationId = returnLocationId;
        checkedOutToId = null;
        checkoutFrom = null;
        checkoutUntil = null;
        status = condition == CheckoutCondition.DAMAGED
                ? AssetStatus.MAINTENANCE
                : AssetStatus.AVAILABLE;
    }
}
