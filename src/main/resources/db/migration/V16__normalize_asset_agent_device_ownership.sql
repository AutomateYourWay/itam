UPDATE agent_devices device
SET asset_id = asset.id,
    hostname = COALESCE(device.hostname, asset.discovered_hostname),
    os_name = COALESCE(device.os_name, asset.discovered_os_name),
    os_version = COALESCE(device.os_version, asset.discovered_os_version),
    arch = COALESCE(device.arch, asset.discovered_arch),
    model = COALESCE(device.model, asset.hardware_model),
    disk_encryption_status = COALESCE(device.disk_encryption_status, asset.disk_encryption_status),
    firewall_status = COALESCE(device.firewall_status, asset.firewall_status),
    last_seen_at = COALESCE(device.last_seen_at, asset.agent_last_seen_at),
    last_inventory_at = COALESCE(device.last_inventory_at, asset.agent_last_inventory_at)
FROM assets asset
WHERE asset.agent_device_id = device.id;

CREATE UNIQUE INDEX IF NOT EXISTS uk_agent_devices_tenant_asset
    ON agent_devices (tenant_id, asset_id)
    WHERE asset_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_agent_hardware_disks_device ON agent_hardware_disks (device_id);
CREATE INDEX IF NOT EXISTS idx_agent_network_interfaces_device ON agent_network_interfaces (device_id);
CREATE INDEX IF NOT EXISTS idx_software_installations_device ON software_installations (device_id);
CREATE INDEX IF NOT EXISTS idx_agent_local_users_device ON agent_local_users (device_id);
CREATE INDEX IF NOT EXISTS idx_agent_services_device ON agent_services (device_id);
CREATE INDEX IF NOT EXISTS idx_agent_security_posture_device ON agent_security_posture (device_id);

ALTER TABLE agent_hardware_disks
    ADD CONSTRAINT fk_agent_hardware_disks_device
        FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE;

ALTER TABLE agent_network_interfaces
    ADD CONSTRAINT fk_agent_network_interfaces_device
        FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE;

ALTER TABLE software_installations
    ADD CONSTRAINT fk_software_installations_device
        FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE;

ALTER TABLE agent_local_users
    ADD CONSTRAINT fk_agent_local_users_device
        FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE;

ALTER TABLE agent_services
    ADD CONSTRAINT fk_agent_services_device
        FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE;

ALTER TABLE agent_security_posture
    ADD CONSTRAINT fk_agent_security_posture_device
        FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE;

DROP INDEX IF EXISTS uk_assets_tenant_agent_device;

ALTER TABLE assets
    DROP COLUMN IF EXISTS agent_device_id,
    DROP COLUMN IF EXISTS discovered_hostname,
    DROP COLUMN IF EXISTS discovered_os_name,
    DROP COLUMN IF EXISTS discovered_os_version,
    DROP COLUMN IF EXISTS discovered_arch,
    DROP COLUMN IF EXISTS hardware_model,
    DROP COLUMN IF EXISTS disk_encryption_status,
    DROP COLUMN IF EXISTS firewall_status,
    DROP COLUMN IF EXISTS agent_last_seen_at,
    DROP COLUMN IF EXISTS agent_last_inventory_at;
