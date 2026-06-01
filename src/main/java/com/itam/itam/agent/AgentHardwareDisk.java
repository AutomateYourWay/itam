package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Latest discovered disk from a hardware inventory snapshot. */
@Entity
@Table(name = "agent_hardware_disks")
public class AgentHardwareDisk extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private UUID snapshotId;

    private String name;

    private Long sizeBytes;

    protected AgentHardwareDisk() {
    }

    public AgentHardwareDisk(
            UUID tenantId,
            UUID deviceId,
            UUID snapshotId,
            String name,
            Long sizeBytes
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.snapshotId = snapshotId;
        this.name = name;
        this.sizeBytes = sizeBytes;
    }
}
