CREATE TABLE submission (
    id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    problem VARCHAR(10000) NOT NULL,
    target_group VARCHAR(250),
    source VARCHAR(20) NOT NULL CHECK (source IN ('formular', 'api', 'email', 'phoenix', 'tidemark')),
    author_id VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status = 'RECEIVED'),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_submission_author_created
    ON submission (author_id, created_at DESC);
