CREATE TABLE attachments (
    id UUID PRIMARY KEY,
    capsule_id UUID NOT NULL REFERENCES capsules(id) ON DELETE CASCADE,
    storage_key TEXT NOT NULL UNIQUE,
    original_filename TEXT NOT NULL,
    mime_type TEXT NOT NULL,
    size_bytes BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_attachments_capsule_id ON attachments(capsule_id);
