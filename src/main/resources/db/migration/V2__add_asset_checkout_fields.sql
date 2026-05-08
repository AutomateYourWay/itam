ALTER TABLE assets
    ADD COLUMN checked_out_to_id UUID,
    ADD COLUMN checkout_from TIMESTAMP WITH TIME ZONE,
    ADD COLUMN checkout_until TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_assets_checked_out_to_id ON assets (checked_out_to_id);
