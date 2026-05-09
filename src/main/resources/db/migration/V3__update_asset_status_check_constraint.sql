ALTER TABLE assets
    DROP CONSTRAINT IF EXISTS assets_status_check;

ALTER TABLE assets
    ADD CONSTRAINT assets_status_check
        CHECK (status IN ('AVAILABLE', 'ASSIGNED', 'CHECKED_OUT', 'RESERVED', 'REPAIR', 'RETIRED'));
