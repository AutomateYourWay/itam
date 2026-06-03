ALTER TABLE assets
    ADD COLUMN warranty_start_date DATE,
    ADD COLUMN warranty_end_date DATE,
    ADD COLUMN warranty_status VARCHAR(50);

ALTER TABLE assets
    DROP CONSTRAINT IF EXISTS assets_status_check;

ALTER TABLE assets
    ADD CONSTRAINT assets_status_check
        CHECK (status IN ('AVAILABLE', 'ASSIGNED', 'CHECKED_OUT', 'RESERVED', 'MAINTENANCE', 'LOST', 'RETIRED'));

CREATE TABLE tags (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    name VARCHAR(100) NOT NULL,
    color VARCHAR(20),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_tags_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX uk_tags_tenant_name_ci ON tags (tenant_id, LOWER(name));
CREATE INDEX idx_tags_tenant_id ON tags (tenant_id);

CREATE TABLE asset_tags (
    asset_id UUID NOT NULL,
    tag_id UUID NOT NULL,
    PRIMARY KEY (asset_id, tag_id),
    CONSTRAINT fk_asset_tags_asset FOREIGN KEY (asset_id) REFERENCES assets (id) ON DELETE CASCADE,
    CONSTRAINT fk_asset_tags_tag FOREIGN KEY (tag_id) REFERENCES tags (id) ON DELETE CASCADE
);

CREATE INDEX idx_asset_tags_tag_id ON asset_tags (tag_id);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    user_id UUID,
    type VARCHAR(80) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT,
    read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_notifications_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_notifications_tenant_read_created ON notifications (tenant_id, read, created_at DESC);

ALTER TABLE users
    ADD COLUMN mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN mfa_secret TEXT,
    ADD COLUMN recovery_codes TEXT;

CREATE TABLE agent_patch_status (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    snapshot_id UUID,
    os_version VARCHAR(160),
    build_number VARCHAR(120),
    security_patch_version VARCHAR(160),
    last_os_update_date TIMESTAMP WITH TIME ZONE,
    available_updates_count INTEGER,
    compliance_status VARCHAR(50) NOT NULL,
    last_updated TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_patch_status_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent_patch_status_device FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent_patch_status_snapshot FOREIGN KEY (snapshot_id) REFERENCES inventory_snapshots (id) ON DELETE SET NULL
);

CREATE UNIQUE INDEX uk_agent_patch_status_device ON agent_patch_status (tenant_id, device_id);
CREATE INDEX idx_agent_patch_status_tenant_compliance ON agent_patch_status (tenant_id, compliance_status);
