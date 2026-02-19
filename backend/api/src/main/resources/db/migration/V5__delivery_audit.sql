-- Add revocation columns to deliveries
ALTER TABLE deliveries
ADD COLUMN revoked_at_utc TIMESTAMPTZ NULL,
ADD COLUMN revoked_reason TEXT NULL;

CREATE INDEX idx_deliveries_revoked ON deliveries(capsule_id, revoked_at_utc);

-- Create audit events table
CREATE TABLE delivery_access_events (
    id UUID PRIMARY KEY,
    delivery_id UUID NOT NULL REFERENCES deliveries(id) ON DELETE CASCADE,
    event_type TEXT NOT NULL, -- CREATED, REDEEM_SUCCESS, REDEEM_INVALID, REDEEM_EXPIRED, REDEEM_USED, REVOKED
    ip VARCHAR(45) NULL,
    user_agent TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_events_delivery_id ON delivery_access_events(delivery_id);
CREATE INDEX idx_events_created_at ON delivery_access_events(created_at);
CREATE INDEX idx_events_type_created ON delivery_access_events(event_type, created_at);
