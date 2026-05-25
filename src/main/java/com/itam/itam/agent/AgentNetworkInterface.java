package com.itam.itam.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Latest discovered network interface from an inventory snapshot. */
@Entity
@Table(name = "agent_network_interfaces")
public class AgentNetworkInterface extends AgentTenantEntity {

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private UUID snapshotId;

    private String name;

    private String macAddress;

    @Column(columnDefinition = "TEXT")
    private String ipAddresses;

    protected AgentNetworkInterface() {
    }

    public AgentNetworkInterface(
            UUID tenantId,
            UUID deviceId,
            UUID snapshotId,
            String name,
            String macAddress,
            String ipAddresses
    ) {
        assignTenant(tenantId);
        this.deviceId = deviceId;
        this.snapshotId = snapshotId;
        this.name = name;
        this.macAddress = macAddress;
        this.ipAddresses = ipAddresses;
    }
}
