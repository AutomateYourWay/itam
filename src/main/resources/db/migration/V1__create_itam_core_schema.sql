CREATE TABLE tenants (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    subdomain VARCHAR(80) NOT NULL,
    subscription_id VARCHAR(120),
    legal_name VARCHAR(180),
    registration_number VARCHAR(120),
    email VARCHAR(180),
    phone_number VARCHAR(60),
    website VARCHAR(200),
    city VARCHAR(120),
    state VARCHAR(120),
    zipcode VARCHAR(30),
    country VARCHAR(120),
    status VARCHAR(40) NOT NULL,
    description VARCHAR(2000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    identification_number VARCHAR(120),
    email VARCHAR(180) NOT NULL,
    role VARCHAR(40) NOT NULL,
    location VARCHAR(160),
    phone_number VARCHAR(60),
    password_hash VARCHAR(255) NOT NULL,
    city VARCHAR(120),
    state VARCHAR(120),
    zipcode VARCHAR(30),
    country VARCHAR(120),
    status VARCHAR(40) NOT NULL,
    department VARCHAR(120),
    team_id UUID,
    manager_id UUID,
    time_zone VARCHAR(80),
    offboarding_date DATE,
    description VARCHAR(2000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_users_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE
);

CREATE TABLE assets (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    name VARCHAR(180) NOT NULL,
    seqs_num VARCHAR(120),
    location_id UUID,
    assigned_to_id UUID,
    reservation_id UUID,
    status VARCHAR(40) NOT NULL,
    ain VARCHAR(120),
    description VARCHAR(2000),
    manufacturer VARCHAR(160),
    bios_serial_number VARCHAR(160),
    purchase_price NUMERIC(19, 2),
    salvage_value NUMERIC(19, 2),
    purchased_on DATE,
    vendor_id UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_assets_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX uk_tenants_subdomain_ci ON tenants (LOWER(subdomain));
CREATE UNIQUE INDEX uk_users_tenant_email_ci ON users (tenant_id, LOWER(email));
CREATE UNIQUE INDEX uk_assets_tenant_ain_ci ON assets (tenant_id, LOWER(ain));
CREATE INDEX idx_users_tenant_id ON users (tenant_id);
CREATE INDEX idx_assets_tenant_id ON assets (tenant_id);
CREATE INDEX idx_assets_assigned_to_id ON assets (assigned_to_id);
