CREATE TABLE vendors (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    name VARCHAR(180) NOT NULL,
    website VARCHAR(200),
    contact_email VARCHAR(180),
    contact_phone VARCHAR(60),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_vendors_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX uk_vendors_tenant_name_ci ON vendors (tenant_id, LOWER(name));
CREATE INDEX idx_vendors_tenant_id ON vendors (tenant_id);

ALTER TABLE assets
    ADD COLUMN asset_type VARCHAR(40) NOT NULL DEFAULT 'MANUAL';

UPDATE assets
SET asset_type = 'DISCOVERED'
WHERE agent_device_id IS NOT NULL;

UPDATE assets
SET vendor_id = NULL
WHERE vendor_id IS NOT NULL;

ALTER TABLE assets
    ADD CONSTRAINT fk_assets_vendor FOREIGN KEY (vendor_id) REFERENCES vendors (id) ON DELETE SET NULL;
