CREATE TABLE csv_import_sessions (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    model VARCHAR(80) NOT NULL,
    user_id UUID NOT NULL,
    status VARCHAR(40) NOT NULL,
    total_rows BIGINT NOT NULL,
    valid_rows BIGINT NOT NULL,
    invalid_rows BIGINT NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_csv_import_sessions_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_csv_import_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE csv_import_rows (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    import_id UUID NOT NULL,
    row_number BIGINT NOT NULL,
    values_json TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_csv_import_rows_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_csv_import_rows_import FOREIGN KEY (import_id) REFERENCES csv_import_sessions (id) ON DELETE CASCADE
);

CREATE INDEX idx_csv_import_sessions_tenant_model_user ON csv_import_sessions (tenant_id, model, user_id);
CREATE INDEX idx_csv_import_rows_import_id_row_number ON csv_import_rows (import_id, row_number);
