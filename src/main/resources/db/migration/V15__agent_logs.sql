CREATE TABLE agent_logs (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    device_id UUID NOT NULL,
    level VARCHAR(20) NOT NULL,
    message TEXT NOT NULL,
    context TEXT,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_agent_logs_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent_logs_device FOREIGN KEY (device_id) REFERENCES agent_devices (id) ON DELETE CASCADE
);

CREATE INDEX idx_agent_logs_device_occurred ON agent_logs (tenant_id, device_id, occurred_at DESC);
