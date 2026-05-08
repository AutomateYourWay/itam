ALTER TABLE assets
    DROP CONSTRAINT IF EXISTS assets_status_check;

UPDATE assets
SET status = 'AVAILABLE'
WHERE status = 'ASSIGNED';

ALTER TABLE assets
    ADD CONSTRAINT assets_status_check
        CHECK (status IN ('AVAILABLE', 'CHECKED_OUT', 'RESERVED', 'REPAIR', 'RETIRED'));

DROP INDEX IF EXISTS idx_assets_assigned_to_id;

ALTER TABLE assets
    DROP COLUMN IF EXISTS assigned_to_id,
    DROP COLUMN IF EXISTS reservation_id;
