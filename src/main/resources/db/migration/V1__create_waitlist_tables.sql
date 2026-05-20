CREATE TABLE waitlists (
    id UUID PRIMARY KEY,
    public_id TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE waitlist_signups (
    id UUID PRIMARY KEY,
    waitlist_id UUID NOT NULL REFERENCES waitlists(id) ON DELETE CASCADE,
    email TEXT NOT NULL,
    tag TEXT,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT uq_waitlist_signups_waitlist_email UNIQUE (waitlist_id, email)
);

CREATE INDEX idx_waitlist_signups_waitlist_joined_at
    ON waitlist_signups(waitlist_id, joined_at);
