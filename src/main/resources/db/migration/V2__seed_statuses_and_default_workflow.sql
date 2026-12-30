-- System statuses, matching the status-library design (backlog parks the
-- agent; needs_decision is a custom parking status for mid-run questions).
INSERT INTO issue_status (key, name, category, parks_agent, is_system) VALUES
    ('backlog',        'Backlog',        'UNSTARTED', TRUE,  TRUE),
    ('todo',           'Todo',           'UNSTARTED', FALSE, TRUE),
    ('in_progress',    'In Progress',    'STARTED',   FALSE, TRUE),
    ('needs_decision', 'Needs Decision', 'STARTED',   TRUE,  FALSE),
    ('in_review',      'In Review',      'STARTED',   FALSE, TRUE),
    ('blocked',        'Blocked',        'STARTED',   FALSE, TRUE),
    ('done',           'Done',           'DONE',      FALSE, TRUE),
    ('cancelled',      'Cancelled',      'CLOSED',    FALSE, TRUE);

-- A default project and workflow so the API is usable immediately.
INSERT INTO project (id, name, description) VALUES
    ('00000000-0000-0000-0000-000000000001', 'Default Project',
     'Seeded project for local development.');

INSERT INTO workflow (id, project_id, name) VALUES
    ('00000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000001', 'Default Workflow');

INSERT INTO workflow_step (workflow_id, status_id, position, rejection_target_status_id)
SELECT '00000000-0000-0000-0000-000000000002', id, ordinal, NULL
FROM issue_status, (VALUES
    ('backlog', 1), ('todo', 2), ('in_progress', 3), ('needs_decision', 4),
    ('in_review', 5), ('blocked', 6), ('done', 7), ('cancelled', 8)
) AS ordering(key, ordinal)
WHERE issue_status.key = ordering.key;

-- In Review, rejected, goes back to In Progress.
UPDATE workflow_step
SET rejection_target_status_id = (SELECT id FROM issue_status WHERE key = 'in_progress')
WHERE workflow_id = '00000000-0000-0000-0000-000000000002'
  AND status_id = (SELECT id FROM issue_status WHERE key = 'in_review');
