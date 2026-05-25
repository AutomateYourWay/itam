package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Latest discovered software installation from an endpoint. */
@Entity
@Table(name = "software_installations")
public class SoftwareInstallation extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private UUID snapshotId;

    @Column(nullable = false)
    private String name;

    private String version;

    private String source;

    protected SoftwareInstallation() {
    }

    public SoftwareInstallation(
            UUID tenantId,
            UUID deviceId,
            UUID snapshotId,
            String name,
            String version,
            String source
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.snapshotId = snapshotId;
        this.name = name;
        this.version = version;
        this.source = source;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public String getName() {
        return name;
    }

    public String getVersion() {
        return version;
    }

    public String getSource() {
        return source;
    }
}
