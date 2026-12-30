CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE project (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    repo_url    VARCHAR(500),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE issue_status (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    key         VARCHAR(100) NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    category    VARCHAR(20) NOT NULL CHECK (category IN ('UNSTARTED', 'STARTED', 'DONE', 'CLOSED')),
    parks_agent BOOLEAN NOT NULL DEFAULT FALSE,
    is_system   BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE workflow (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id  UUID NOT NULL REFERENCES project (id),
    name        VARCHAR(200) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE workflow_step (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workflow_id             UUID NOT NULL REFERENCES workflow (id),
    status_id               UUID NOT NULL REFERENCES issue_status (id),
    position                INT NOT NULL,
    rejection_target_status_id UUID REFERENCES issue_status (id),
    UNIQUE (workflow_id, status_id),
    UNIQUE (workflow_id, position)
);

CREATE TABLE issue (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id      UUID NOT NULL REFERENCES project (id),
    workflow_id     UUID NOT NULL REFERENCES workflow (id),
    status_id       UUID NOT NULL REFERENCES issue_status (id),
    title           VARCHAR(300) NOT NULL,
    description     TEXT,
    assignee_type   VARCHAR(20) NOT NULL CHECK (assignee_type IN ('MEMBER', 'AGENT', 'SQUAD')),
    assignee_name   VARCHAR(200),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_issue_project ON issue (project_id);
CREATE INDEX idx_issue_status ON issue (status_id);

CREATE TABLE issue_status_history (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    issue_id        UUID NOT NULL REFERENCES issue (id),
    from_status_id  UUID REFERENCES issue_status (id),
    to_status_id    UUID NOT NULL REFERENCES issue_status (id),
    changed_by      VARCHAR(200),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_issue_status_history_issue ON issue_status_history (issue_id);

CREATE TABLE execution_log (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    issue_id    UUID NOT NULL REFERENCES issue (id),
    model       VARCHAR(100) NOT NULL,
    prompt      TEXT NOT NULL,
    output      TEXT,
    status      VARCHAR(20) NOT NULL CHECK (status IN ('SUCCESS', 'FAILURE')),
    error       TEXT,
    duration_ms BIGINT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_execution_log_issue ON execution_log (issue_id);
