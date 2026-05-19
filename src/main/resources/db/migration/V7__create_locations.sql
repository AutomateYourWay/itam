CREATE TABLE locations (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    name VARCHAR(180) NOT NULL,
    address VARCHAR(240),
    city VARCHAR(120),
    zip VARCHAR(30),
    country VARCHAR(120),
    parent_location_id UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_locations_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT uk_locations_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT fk_locations_parent FOREIGN KEY (parent_location_id) REFERENCES locations (id) ON DELETE SET NULL
);

CREATE INDEX idx_locations_tenant_id ON locations (tenant_id);
CREATE INDEX idx_locations_parent_location_id ON locations (parent_location_id);

ALTER TABLE assets
    ADD CONSTRAINT fk_assets_location
        FOREIGN KEY (location_id)
        REFERENCES locations (id)
        ON DELETE SET NULL
        NOT VALID;

ALTER TABLE reservations
    ADD CONSTRAINT fk_reservations_location
        FOREIGN KEY (location_id)
        REFERENCES locations (id)
        NOT VALID;
