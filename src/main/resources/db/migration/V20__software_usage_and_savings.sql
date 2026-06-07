ALTER TABLE software_installations
    ADD COLUMN last_used_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_software_installations_last_used
    ON software_installations (tenant_id, last_used_at);
