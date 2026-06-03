package com.itam.itam.agent;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/** Latest OS patch posture for an enrolled endpoint. */
@Entity
@Table(name = "agent_patch_status")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class AgentPatchStatus extends TenantScopedEntity {

    @Column(nullable = false)
    private UUID deviceId;

    private UUID snapshotId;

    private String osVersion;

    private String buildNumber;

    private String securityPatchVersion;

    private Instant lastOsUpdateDate;

    private Integer availableUpdatesCount;

    @Column(nullable = false)
    private String complianceStatus;

    @Column(nullable = false)
    private Instant lastUpdated;

    protected AgentPatchStatus() {
    }

    public AgentPatchStatus(UUID tenantId, UUID deviceId) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
    }

    public void update(
            UUID snapshotId,
            String osVersion,
            String buildNumber,
            String securityPatchVersion,
            Instant lastOsUpdateDate,
            Integer availableUpdatesCount,
            String complianceStatus,
            Instant lastUpdated
    ) {
        this.snapshotId = snapshotId;
        this.osVersion = osVersion;
        this.buildNumber = buildNumber;
        this.securityPatchVersion = securityPatchVersion;
        this.lastOsUpdateDate = lastOsUpdateDate;
        this.availableUpdatesCount = availableUpdatesCount;
        this.complianceStatus = complianceStatus;
        this.lastUpdated = lastUpdated;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public UUID getSnapshotId() {
        return snapshotId;
    }

    public String getOsVersion() {
        return osVersion;
    }

    public String getBuildNumber() {
        return buildNumber;
    }

    public String getSecurityPatchVersion() {
        return securityPatchVersion;
    }

    public Instant getLastOsUpdateDate() {
        return lastOsUpdateDate;
    }

    public Integer getAvailableUpdatesCount() {
        return availableUpdatesCount;
    }

    public String getComplianceStatus() {
        return complianceStatus;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }
}
