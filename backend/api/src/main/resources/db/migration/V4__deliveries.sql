CREATE TABLE deliveries (
    id UUID PRIMARY KEY,
    capsule_id UUID NOT NULL REFERENCES capsules(id) ON DELETE CASCADE,
    recipient_email TEXT,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at_utc TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    used_at TIMESTAMPTZ,
    used_ip VARCHAR(45),
    used_user_agent TEXT
);

CREATE INDEX idx_deliveries_capsule_id ON deliveries(capsule_id);
CREATE INDEX idx_deliveries_expires_at_utc ON deliveries(expires_at_utc);

-- Partial index for fast lookup of valid tokens
CREATE INDEX idx_deliveries_valid_tokens ON deliveries(token_hash) WHERE used_at IS NULL;
