CREATE TABLE software_products (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    publisher VARCHAR(160),
    name VARCHAR(255) NOT NULL,
    edition VARCHAR(120),
    normalized_key VARCHAR(512) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_software_products_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX uk_software_products_tenant_normalized
    ON software_products (tenant_id, normalized_key);
CREATE INDEX idx_software_products_tenant_name
    ON software_products (tenant_id, LOWER(name));

CREATE TABLE software_license_entitlements (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    product_id UUID NOT NULL,
    license_metric VARCHAR(40) NOT NULL,
    quantity INTEGER NOT NULL,
    contract_number VARCHAR(120),
    starts_on DATE,
    expires_on DATE,
    renewal_notice_on DATE,
    cost_amount NUMERIC(19, 2),
    cost_currency VARCHAR(3),
    owner VARCHAR(160),
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_software_license_entitlements_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_software_license_entitlements_product FOREIGN KEY (product_id) REFERENCES software_products (id) ON DELETE CASCADE,
    CONSTRAINT chk_software_license_entitlements_quantity CHECK (quantity >= 0)
);

CREATE INDEX idx_software_license_entitlements_tenant_product
    ON software_license_entitlements (tenant_id, product_id);
CREATE INDEX idx_software_license_entitlements_expires
    ON software_license_entitlements (tenant_id, expires_on);
