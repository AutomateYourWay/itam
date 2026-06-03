UPDATE agent_devices device
SET asset_id = asset.id
FROM assets asset
WHERE asset.agent_device_id = device.id
  AND device.asset_id IS NULL;

ALTER TABLE agent_devices
    DROP CONSTRAINT IF EXISTS fk_agent_devices_asset;

ALTER TABLE agent_devices
    ADD CONSTRAINT fk_agent_devices_asset
        FOREIGN KEY (asset_id) REFERENCES assets (id) ON DELETE CASCADE;
