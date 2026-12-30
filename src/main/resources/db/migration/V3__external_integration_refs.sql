-- Links from a board issue to the external ticket/page it's mirrored to or
-- from. Nullable: most issues never touch any of these.
ALTER TABLE issue ADD COLUMN external_github_url VARCHAR(500);
ALTER TABLE issue ADD COLUMN external_jira_key VARCHAR(50);
ALTER TABLE issue ADD COLUMN external_confluence_page_id VARCHAR(100);

-- Dedupes inbound webhook intake (GitHub issue / Jira ticket -> board issue)
-- so a redelivered webhook doesn't create a second board issue.
CREATE UNIQUE INDEX idx_issue_external_github_url ON issue (external_github_url) WHERE external_github_url IS NOT NULL;
CREATE UNIQUE INDEX idx_issue_external_jira_key ON issue (external_jira_key) WHERE external_jira_key IS NOT NULL;
