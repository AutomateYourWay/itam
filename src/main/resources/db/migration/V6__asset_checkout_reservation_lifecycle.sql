ALTER TABLE tenants
    ADD COLUMN overdue_escalation_days INTEGER NOT NULL DEFAULT 3;

UPDATE assets
SET status = 'MAINTENANCE'
WHERE status = 'REPAIR';

UPDATE assets
SET status = 'AVAILABLE'
WHERE status = 'RESERVED';

ALTER TABLE assets
    DROP CONSTRAINT IF EXISTS assets_status_check;

ALTER TABLE assets
    ADD CONSTRAINT assets_status_check
        CHECK (status IN ('AVAILABLE', 'CHECKED_OUT', 'MAINTENANCE', 'RETIRED'));

ALTER TABLE reservations
    ADD COLUMN status VARCHAR(40) NOT NULL DEFAULT 'RESERVED';

ALTER TABLE reservations
    ADD CONSTRAINT reservations_status_check
        CHECK (status IN ('RESERVED', 'FULFILLED', 'EXPIRED', 'CANCELLED'));

ALTER TABLE reservations
    DROP CONSTRAINT IF EXISTS reservations_no_asset_overlap;

ALTER TABLE reservations
    ADD CONSTRAINT reservations_no_active_asset_overlap
        EXCLUDE USING gist (
            tenant_id WITH =,
            asset_id WITH =,
            tstzrange(date_from, date_to, '[)') WITH &&
        )
        WHERE (status = 'RESERVED');

CREATE INDEX idx_assets_checkout_until ON assets (checkout_until);
CREATE INDEX idx_reservations_status ON reservations (status);
