ALTER TABLE assets
    ADD COLUMN IF NOT EXISTS agent_device_id UUID,
    ADD COLUMN IF NOT EXISTS discovered_hostname VARCHAR(255),
    ADD COLUMN IF NOT EXISTS discovered_os_name VARCHAR(80),
    ADD COLUMN IF NOT EXISTS discovered_os_version VARCHAR(120),
    ADD COLUMN IF NOT EXISTS discovered_arch VARCHAR(80),
    ADD COLUMN IF NOT EXISTS hardware_model VARCHAR(180),
    ADD COLUMN IF NOT EXISTS disk_encryption_status VARCHAR(80),
    ADD COLUMN IF NOT EXISTS firewall_status VARCHAR(80),
    ADD COLUMN IF NOT EXISTS agent_last_seen_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN IF NOT EXISTS agent_last_inventory_at TIMESTAMP WITH TIME ZONE;

UPDATE assets asset
SET agent_device_id = COALESCE(asset.agent_device_id, device.id),
    discovered_hostname = COALESCE(asset.discovered_hostname, device.hostname),
    discovered_os_name = COALESCE(asset.discovered_os_name, device.os_name),
    discovered_os_version = COALESCE(asset.discovered_os_version, device.os_version),
    discovered_arch = COALESCE(asset.discovered_arch, device.arch),
    hardware_model = COALESCE(asset.hardware_model, device.model),
    disk_encryption_status = COALESCE(asset.disk_encryption_status, device.disk_encryption_status),
    firewall_status = COALESCE(asset.firewall_status, device.firewall_status),
    agent_last_seen_at = COALESCE(asset.agent_last_seen_at, device.last_seen_at),
    agent_last_inventory_at = COALESCE(asset.agent_last_inventory_at, device.last_inventory_at)
FROM agent_devices device
WHERE device.asset_id = asset.id;

CREATE UNIQUE INDEX IF NOT EXISTS uk_assets_tenant_agent_device
    ON assets (tenant_id, agent_device_id)
    WHERE agent_device_id IS NOT NULL;
