CREATE TABLE portfolio (
    id VARCHAR(100) PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    scoring_method VARCHAR(20) NOT NULL CHECK (scoring_method IN ('RICE', 'WSJF'))
);

INSERT INTO portfolio (id, name, scoring_method)
VALUES ('default', 'Default portfolio', 'RICE');

CREATE TABLE idea (
    id UUID PRIMARY KEY,
    idea_ref VARCHAR(50) NOT NULL UNIQUE,
    portfolio_id VARCHAR(100) NOT NULL REFERENCES portfolio(id),
    title VARCHAR(200) NOT NULL,
    problem VARCHAR(10000) NOT NULL,
    target_group VARCHAR(250),
    expected_metric VARCHAR(200),
    expected_baseline VARCHAR(200),
    expected_target VARCHAR(200),
    status VARCHAR(20) NOT NULL CHECK (
        status IN ('PROPOSED', 'TRIAGED', 'PRIORITIZED', 'ACCEPTED', 'DEFERRED', 'REJECTED', 'MERGED')
    ),
    created_by VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

ALTER TABLE submission
    ADD COLUMN idea_id UUID REFERENCES idea(id);

ALTER TABLE submission
    DROP CONSTRAINT submission_status_check,
    ADD CONSTRAINT submission_status_check
        CHECK (status IN ('RECEIVED', 'TRIAGED', 'MERGED'));

CREATE INDEX idx_submission_idea ON submission (idea_id);

CREATE TABLE idea_score (
    id UUID PRIMARY KEY,
    idea_id UUID NOT NULL REFERENCES idea(id),
    method VARCHAR(20) NOT NULL CHECK (method IN ('RICE', 'WSJF')),
    reach NUMERIC(14, 2),
    impact NUMERIC(4, 2),
    confidence NUMERIC(5, 2),
    effort NUMERIC(14, 2),
    value NUMERIC(18, 4) NOT NULL,
    scored_by VARCHAR(255) NOT NULL,
    scored_at TIMESTAMPTZ NOT NULL,
    version INTEGER NOT NULL CHECK (version > 0),
    UNIQUE (idea_id, version),
    CHECK (
        (method = 'RICE' AND reach IS NOT NULL AND impact IS NOT NULL AND confidence IS NOT NULL AND effort IS NOT NULL)
        OR method = 'WSJF'
    )
);

CREATE INDEX idx_idea_score_latest ON idea_score (idea_id, version DESC);

CREATE TABLE idea_decision (
    id UUID PRIMARY KEY,
    idea_id UUID NOT NULL REFERENCES idea(id),
    outcome VARCHAR(20) NOT NULL CHECK (outcome IN ('ACCEPTED', 'DEFERRED', 'REJECTED')),
    reason VARCHAR(2000) NOT NULL CHECK (length(trim(reason)) >= 20),
    decided_by VARCHAR(255) NOT NULL,
    decided_at TIMESTAMPTZ NOT NULL,
    resubmit_on DATE,
    CHECK ((outcome = 'DEFERRED' AND resubmit_on IS NOT NULL) OR outcome <> 'DEFERRED')
);

CREATE INDEX idx_idea_decision_history ON idea_decision (idea_id, decided_at DESC);

CREATE TABLE audit_chain_head (
    id SMALLINT PRIMARY KEY CHECK (id = 1),
    current_hash CHAR(64)
);

INSERT INTO audit_chain_head (id, current_hash) VALUES (1, NULL);

CREATE TABLE audit_entry (
    sequence_no BIGSERIAL NOT NULL UNIQUE,
    id UUID PRIMARY KEY,
    object_ref VARCHAR(100) NOT NULL,
    action VARCHAR(100) NOT NULL,
    actor VARCHAR(255) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    details TEXT NOT NULL,
    prev_hash CHAR(64),
    hash CHAR(64) NOT NULL,
    CHECK (prev_hash IS NULL OR length(prev_hash) = 64)
);

CREATE INDEX idx_audit_object_time ON audit_entry (object_ref, occurred_at);

CREATE TABLE event_outbox (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'DELIVERED')),
    attempt_count INTEGER NOT NULL DEFAULT 0 CHECK (attempt_count >= 0),
    available_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_event_outbox_pending ON event_outbox (available_at, created_at)
    WHERE status = 'PENDING';
