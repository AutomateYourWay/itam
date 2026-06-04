ALTER TABLE notifications
    ADD COLUMN resource_type VARCHAR(100),
    ADD COLUMN resource_id UUID,
    ADD COLUMN threshold_days INTEGER,
    ADD COLUMN notification_date DATE;

CREATE UNIQUE INDEX uk_notifications_generated_threshold_day
    ON notifications (tenant_id, type, resource_type, resource_id, threshold_days, notification_date)
    WHERE resource_type IS NOT NULL
      AND resource_id IS NOT NULL
      AND threshold_days IS NOT NULL
      AND notification_date IS NOT NULL;

CREATE INDEX idx_notifications_generated_resource
    ON notifications (tenant_id, resource_type, resource_id, created_at DESC);
