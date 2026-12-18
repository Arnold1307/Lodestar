ALTER TABLE idea
    ADD COLUMN handoff_status VARCHAR(20) NOT NULL DEFAULT 'NOT_REQUIRED'
        CHECK (handoff_status IN ('NOT_REQUIRED', 'PENDING', 'DELIVERED', 'FAILED'));

ALTER TABLE event_outbox
    DROP CONSTRAINT event_outbox_status_check,
    ADD CONSTRAINT event_outbox_status_check
        CHECK (status IN ('PENDING', 'SENDING', 'DELIVERED', 'DEAD_LETTER')),
    ADD COLUMN idea_id UUID REFERENCES idea(id),
    ADD COLUMN trace_id CHAR(32) NOT NULL DEFAULT replace(gen_random_uuid()::text, '-', ''),
    ADD COLUMN occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN source_system VARCHAR(100) NOT NULL DEFAULT 'lodestar',
    ADD COLUMN source_instance VARCHAR(200) NOT NULL DEFAULT 'local',
    ADD COLUMN lease_until TIMESTAMPTZ,
    ADD COLUMN receiver_receipt JSONB,
    ADD COLUMN last_error VARCHAR(2000),
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE INDEX idx_event_outbox_lease ON event_outbox (lease_until)
    WHERE status = 'SENDING';
