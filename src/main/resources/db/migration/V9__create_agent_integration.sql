ALTER TABLE assets
    ADD COLUMN agent_device_id UUID,
    ADD COLUMN discovered_hostname VARCHAR(255),
    ADD COLUMN discovered_os_name VARCHAR(80),
    ADD COLUMN discovered_os_version VARCHAR(120),
    ADD COLUMN discovered_arch VARCHAR(80),
    ADD COLUMN hardware_model VARCHAR(180),
    ADD COLUMN disk_encryption_status VARCHAR(80),
    ADD COLUMN firewall_status VARCHAR(80),
    ADD COLUMN agent_last_seen_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN agent_last_inventory_at TIMESTAMP WITH TIME ZONE;

CREATE UNIQUE INDEX uk_assets_tenant_agent_device ON assets (tenant_id, agent_device_id)
    WHERE agent_device_id IS NOT NULL;

CREATE TABLE agent_enrollment_tokens (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    max_uses INTEGER NOT NULL,
    used_count INTEGER NOT NULL,
    labels VARCHAR(500),
    created_by UUID,
    revoked_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_enrollment_tokens_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX uk_agent_enrollment_tokens_hash ON agent_enrollment_tokens (token_hash);
CREATE INDEX idx_agent_enrollment_tokens_tenant ON agent_enrollment_tokens (tenant_id);

CREATE TABLE agent_devices (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    asset_id UUID,
    hostname VARCHAR(255),
    os_name VARCHAR(80),
    os_version VARCHAR(120),
    arch VARCHAR(80),
    model VARCHAR(180),
    manufacturer VARCHAR(160),
    serial_number VARCHAR(160),
    agent_version VARCHAR(80),
    health_status VARCHAR(80),
    privacy_mode VARCHAR(40),
    queued_events INTEGER,
    enrolled_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_seen_at TIMESTAMP WITH TIME ZONE,
    last_inventory_at TIMESTAMP WITH TIME ZONE,
    disk_encryption_status VARCHAR(80),
    firewall_status VARCHAR(80),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_devices_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent_devices_asset FOREIGN KEY (asset_id) REFERENCES assets (id) ON DELETE SET NULL
);

CREATE INDEX idx_agent_devices_tenant ON agent_devices (tenant_id);
CREATE INDEX idx_agent_devices_asset ON agent_devices (asset_id);

CREATE TABLE agent_tokens (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    last_used_at TIMESTAMP WITH TIME ZONE,
    revoked_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_tokens_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent_tokens_device FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX uk_agent_tokens_hash ON agent_tokens (token_hash);
CREATE INDEX idx_agent_tokens_device ON agent_tokens (device_id);

CREATE TABLE agent_heartbeats (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    agent_version VARCHAR(80),
    health_status VARCHAR(80),
    privacy_mode VARCHAR(40),
    queued_events INTEGER,
    collected_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_heartbeats_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent_heartbeats_device FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE
);

CREATE INDEX idx_agent_heartbeats_device_collected ON agent_heartbeats (device_id, collected_at DESC);

CREATE TABLE inventory_snapshots (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    agent_name VARCHAR(120),
    agent_version VARCHAR(80),
    privacy_mode VARCHAR(40),
    raw_json TEXT NOT NULL,
    collected_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_inventory_snapshots_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_inventory_snapshots_device FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE
);

CREATE INDEX idx_inventory_snapshots_device_collected ON inventory_snapshots (device_id, collected_at DESC);

CREATE TABLE agent_hardware_disks (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    snapshot_id UUID NOT NULL,
    name VARCHAR(255),
    size_bytes BIGINT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_hardware_disks_snapshot FOREIGN KEY (snapshot_id) REFERENCES inventory_snapshots (id) ON DELETE CASCADE
);

CREATE TABLE agent_network_interfaces (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    snapshot_id UUID NOT NULL,
    name VARCHAR(255),
    mac_address VARCHAR(255),
    ip_addresses TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_network_interfaces_snapshot FOREIGN KEY (snapshot_id) REFERENCES inventory_snapshots (id) ON DELETE CASCADE
);

CREATE TABLE software_installations (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    snapshot_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    version VARCHAR(255),
    source VARCHAR(120),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_software_installations_snapshot FOREIGN KEY (snapshot_id) REFERENCES inventory_snapshots (id) ON DELETE CASCADE
);

CREATE INDEX idx_software_installations_device_name ON software_installations (device_id, LOWER(name));

CREATE TABLE agent_local_users (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    snapshot_id UUID NOT NULL,
    username VARCHAR(255),
    is_admin BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_local_users_snapshot FOREIGN KEY (snapshot_id) REFERENCES inventory_snapshots (id) ON DELETE CASCADE
);

CREATE TABLE agent_services (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    snapshot_id UUID NOT NULL,
    name VARCHAR(255),
    status VARCHAR(120),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_services_snapshot FOREIGN KEY (snapshot_id) REFERENCES inventory_snapshots (id) ON DELETE CASCADE
);

CREATE TABLE agent_security_posture (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    snapshot_id UUID NOT NULL,
    disk_encryption_status VARCHAR(80),
    disk_encryption_detail TEXT,
    firewall_status VARCHAR(80),
    firewall_detail TEXT,
    screen_lock_status VARCHAR(80),
    screen_lock_detail TEXT,
    os_updates_status VARCHAR(80),
    os_updates_detail TEXT,
    admin_user_count INTEGER,
    risk_hints TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_security_posture_snapshot FOREIGN KEY (snapshot_id) REFERENCES inventory_snapshots (id) ON DELETE CASCADE
);

CREATE TABLE agent_policies (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID,
    heartbeat_interval_seconds INTEGER NOT NULL,
    inventory_interval_seconds INTEGER NOT NULL,
    allow_scripts BOOLEAN NOT NULL,
    script_timeout_seconds INTEGER NOT NULL,
    max_command_output_bytes INTEGER NOT NULL,
    enabled_collectors TEXT NOT NULL,
    privacy_mode_override VARCHAR(40),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_policies_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent_policies_device FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX uk_agent_policies_tenant_default ON agent_policies (tenant_id)
    WHERE device_id IS NULL;
CREATE UNIQUE INDEX uk_agent_policies_device ON agent_policies (tenant_id, device_id)
    WHERE device_id IS NOT NULL;

CREATE TABLE agent_commands (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    type VARCHAR(80) NOT NULL,
    payload_json TEXT NOT NULL,
    status VARCHAR(40) NOT NULL,
    created_by UUID,
    delivered_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_commands_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent_commands_device FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE
);

CREATE INDEX idx_agent_commands_device_status_created ON agent_commands (device_id, status, created_at);

CREATE TABLE agent_command_results (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    command_id UUID NOT NULL,
    device_id UUID NOT NULL,
    success BOOLEAN NOT NULL,
    exit_code INTEGER,
    stdout TEXT,
    stderr TEXT,
    message TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_command_results_command FOREIGN KEY (command_id) REFERENCES agent_commands (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent_command_results_device FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX uk_agent_command_results_command ON agent_command_results (command_id);

CREATE TABLE agent_audit_events (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID,
    actor_user_id UUID,
    event_type VARCHAR(120) NOT NULL,
    detail_json TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_audit_events_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE
);

CREATE INDEX idx_agent_audit_events_tenant_created ON agent_audit_events (tenant_id, created_at DESC);
