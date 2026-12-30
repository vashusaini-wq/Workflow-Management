# Workflow Management

A Spring Boot + PostgreSQL implementation of an agentic collaboration
workspace's core workflow engine: projects, a status library, workflows
(ordered status columns with rejection paths), issues assignable to a
member, an agent, or a squad, and **Claude as the execution engine** for
agent-assigned issues.

This is a from-scratch Java implementation of the workflow design
described in the project's design doc — it does not reuse or copy any
Multica source code.

## How it works

1. An issue is assigned `assigneeType: AGENT` and moved into an auto-start
   status (`todo` or `in_progress`).
2. `IssueService` detects this and hands the issue to
   `ClaudeAgentExecutionService`, which runs asynchronously.
3. The service builds a prompt from the issue's title/description and its
   project's context, calls the Anthropic Messages API, and records the
   result in `execution_log`.
4. On success the issue moves to `in_review` (the human review gate); on
   failure it moves to `blocked`.

Statuses that are flagged `parksAgent = true` (`backlog`, `needs_decision`)
never trigger a run — they're explicitly for queuing work or parking an
issue on a question only a human can answer.

## Running locally

```bash
createdb workflow_management   # or point DATABASE_URL at an existing instance
export ANTHROPIC_API_KEY=sk-ant-...   # omit to run with agent execution disabled
./mvnw spring-boot:run
```

Environment variables (all optional, see `application.yml` for defaults):

| Variable | Default | Purpose |
| --- | --- | --- |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/workflow_management` | JDBC URL |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | `workflow_management` | DB credentials |
| `ANTHROPIC_API_KEY` | (empty) | Enables agent execution when set |
| `ANTHROPIC_MODEL` | `claude-sonnet-4-5` | Model used for agent runs |
| `PORT` | `8080` | HTTP port |

Flyway seeds the status library, a default project, and a default
workflow on first boot (`V2__seed_statuses_and_default_workflow.sql`).

## API

| Method | Path | Purpose |
| --- | --- | --- |
| `GET/POST` | `/api/projects` | List / create projects |
| `GET/POST` | `/api/statuses` | List / create statuses |
| `GET/POST` | `/api/workflows` | List / create workflows |
| `GET/POST` | `/api/workflows/{id}/steps` | List / add workflow steps |
| `GET/POST` | `/api/issues` | List / create issues |
| `POST` | `/api/issues/{id}/transition` | Move an issue to another status in its workflow |
| `GET` | `/api/issues/{id}/executions` | Claude's execution log for the issue |

### Example: create and run an agent-assigned issue

```bash
# Default project + workflow are seeded with fixed IDs:
PROJECT=00000000-0000-0000-0000-000000000001
WORKFLOW=00000000-0000-0000-0000-000000000002
TODO_STATUS=$(curl -s localhost:8080/api/statuses | jq -r '.[] | select(.key=="todo") | .id')

curl -s -X POST localhost:8080/api/issues \
  -H 'content-type: application/json' \
  -d "{\"projectId\":\"$PROJECT\",\"workflowId\":\"$WORKFLOW\",\"initialStatusId\":\"$TODO_STATUS\",\"title\":\"Add rate limiting to /api/login\",\"assigneeType\":\"AGENT\",\"assigneeName\":\"claude-agent\"}"
```

The issue moves to `in_review` (or `blocked`) once Claude's run finishes —
check `/api/issues/{id}/executions` for the transcript.

## Design doc

See the accompanying workflow design doc for how this maps onto the
original "Agentic Collaboration Workspace & Workflow Management Platform"
brief: status library, workflow stages, squads (not yet implemented here —
this is the core engine), autopilots, and GitHub/Jira/Confluence
integration tradeoffs.
