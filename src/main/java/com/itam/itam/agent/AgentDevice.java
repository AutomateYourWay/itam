package com.itam.itam.agent;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/** Device identity and latest known endpoint-agent state. */
@Entity
@Table(name = "agent_devices")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class AgentDevice extends TenantScopedEntity {

    private UUID assetId;

    private String hostname;

    private String osName;

    private String osVersion;

    private String arch;

    private String model;

    private String manufacturer;

    private String serialNumber;

    private String agentVersion;

    private String healthStatus;

    private String privacyMode;

    private Integer queuedEvents;

    @Column(nullable = false)
    private Instant enrolledAt;

    private Instant lastSeenAt;

    private Instant lastInventoryAt;

    private String diskEncryptionStatus;

    private String firewallStatus;

    protected AgentDevice() {
    }

    public AgentDevice(final UUID tenantId, final String agentVersion, final Instant enrolledAt) {
        assignTenant(tenantId);
        this.agentVersion = agentVersion;
        this.enrolledAt = enrolledAt;
        this.lastSeenAt = enrolledAt;
    }

    public UUID getAssetId() {
        return assetId;
    }

    public String getHostname() {
        return hostname;
    }

    public String getOsName() {
        return osName;
    }

    public String getOsVersion() {
        return osVersion;
    }

    public String getArch() {
        return arch;
    }

    public String getModel() {
        return model;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public String getAgentVersion() {
        return agentVersion;
    }

    public String getHealthStatus() {
        return healthStatus;
    }

    public String getPrivacyMode() {
        return privacyMode;
    }

    public Integer getQueuedEvents() {
        return queuedEvents;
    }

    public Instant getEnrolledAt() {
        return enrolledAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public Instant getLastInventoryAt() {
        return lastInventoryAt;
    }

    public String getDiskEncryptionStatus() {
        return diskEncryptionStatus;
    }

    public String getFirewallStatus() {
        return firewallStatus;
    }

    public void attachAsset(UUID assetId) {
        this.assetId = assetId;
    }

    public void recordHeartbeat(
            String agentVersion,
            String healthStatus,
            String privacyMode,
            Integer queuedEvents,
            Instant collectedAt
    ) {
        this.agentVersion = agentVersion;
        this.healthStatus = healthStatus;
        this.privacyMode = privacyMode;
        this.queuedEvents = queuedEvents;
        this.lastSeenAt = collectedAt;
    }

    public void applyInventory(
            String agentVersion,
            String hostname,
            String osName,
            String osVersion,
            String arch,
            String model,
            String manufacturer,
            String serialNumber,
            String diskEncryptionStatus,
            String firewallStatus,
            Instant collectedAt
    ) {
        this.agentVersion = agentVersion;
        this.hostname = hostname;
        this.osName = osName;
        this.osVersion = osVersion;
        this.arch = arch;
        this.model = model;
        this.manufacturer = manufacturer;
        if (serialNumber != null && !serialNumber.isBlank()
                && !"redacted".equalsIgnoreCase(serialNumber)) {
            this.serialNumber = serialNumber;
        }
        this.diskEncryptionStatus = diskEncryptionStatus;
        this.firewallStatus = firewallStatus;
        this.lastInventoryAt = collectedAt;
        this.lastSeenAt = collectedAt;
    }
}
