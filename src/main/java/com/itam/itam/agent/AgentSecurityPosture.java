package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Latest security posture signals discovered on an endpoint. */
@Entity
@Table(name = "agent_security_posture")
public class AgentSecurityPosture extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private UUID snapshotId;

    private String diskEncryptionStatus;

    @Column(columnDefinition = "TEXT")
    private String diskEncryptionDetail;

    private String firewallStatus;

    @Column(columnDefinition = "TEXT")
    private String firewallDetail;

    private String screenLockStatus;

    @Column(columnDefinition = "TEXT")
    private String screenLockDetail;

    private String osUpdatesStatus;

    @Column(columnDefinition = "TEXT")
    private String osUpdatesDetail;

    private Integer adminUserCount;

    @Column(columnDefinition = "TEXT")
    private String riskHints;

    protected AgentSecurityPosture() {
    }

    public AgentSecurityPosture(
            UUID tenantId,
            UUID deviceId,
            UUID snapshotId,
            String diskEncryptionStatus,
            String diskEncryptionDetail,
            String firewallStatus,
            String firewallDetail,
            String screenLockStatus,
            String screenLockDetail,
            String osUpdatesStatus,
            String osUpdatesDetail,
            Integer adminUserCount,
            String riskHints
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.snapshotId = snapshotId;
        this.diskEncryptionStatus = diskEncryptionStatus;
        this.diskEncryptionDetail = diskEncryptionDetail;
        this.firewallStatus = firewallStatus;
        this.firewallDetail = firewallDetail;
        this.screenLockStatus = screenLockStatus;
        this.screenLockDetail = screenLockDetail;
        this.osUpdatesStatus = osUpdatesStatus;
        this.osUpdatesDetail = osUpdatesDetail;
        this.adminUserCount = adminUserCount;
        this.riskHints = riskHints;
    }
}
