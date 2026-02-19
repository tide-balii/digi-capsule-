CREATE TABLE capsules (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    body_text TEXT NOT NULL,
    unlock_at_utc TIMESTAMP WITH TIME ZONE NOT NULL,
    status TEXT NOT NULL DEFAULT 'scheduled',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_capsules_user_id ON capsules(user_id);
CREATE INDEX idx_capsules_unlock_at_utc ON capsules(unlock_at_utc);
CREATE INDEX idx_capsules_user_id_unlock_at_utc ON capsules(user_id, unlock_at_utc);
