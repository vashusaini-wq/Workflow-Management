# Workflow Management

A Spring Boot + PostgreSQL backend, a Next.js board frontend, and real
GitHub/Jira/Confluence connectors implementing an agentic collaboration
workspace's core workflow engine: projects, a status library, workflows
(ordered status columns with rejection paths), issues assignable to a
member, an agent, or a squad, and **Claude as the execution engine** for
agent-assigned issues.

This is a from-scratch Java/TypeScript implementation of the workflow
design described in the project's design doc — it does not reuse or copy
any Multica source code.

## How it works

**Jira is the primary trigger**, not this app's own board: a story's own
Jira workflow decides when work starts. When a Jira issue transitions to
the status configured as "To Do" (`JIRA_TODO_STATUS_NAME`, default `"To
Do"`), the Jira webhook assigns the mirrored board issue to the agent and
moves it into `todo` — or, if Jira never told us about the issue before,
creates it directly in `todo` with an agent assignee. Either way that's
the same `AssigneeType.AGENT` + auto-start-status condition the board API
itself uses, so:

1. An issue is assigned `assigneeType: AGENT` and moved into an auto-start
   status (`todo` or `in_progress`) — via the Jira "To Do" webhook, or
   directly through the REST API/board for issues that don't come from
   Jira.
2. `IssueService` publishes an event once that transition commits;
   `ClaudeAgentExecutionService` picks it up and runs asynchronously.
3. The service builds a prompt from the issue's title/description and its
   project's context, calls the Anthropic Messages API, and records the
   result in `execution_log`.
4. On success the issue moves to `in_review` (the human review gate); on
   failure it moves to `blocked`.

Statuses that are flagged `parksAgent = true` (`backlog`, `needs_decision`)
never trigger a run — they're explicitly for queuing work or parking an
issue on a question only a human can answer. The Next.js board and REST
API still work and are useful for inspecting runs and execution logs, but
they're a secondary view now — the intended entry point is Jira's own
"To Do" column.

## Running locally

```bash
# Backend + Postgres
docker compose up -d postgres   # or point DATABASE_URL at an existing instance
export ANTHROPIC_API_KEY=sk-ant-...   # omit to run with agent execution disabled
./mvnw spring-boot:run

# Frontend (separate terminal)
cd web
npm install
cp .env.example .env.local   # NEXT_PUBLIC_API_BASE_URL=http://localhost:8080
npm run dev
```

Open http://localhost:3000, create a project, and create an issue. Visit
the project's board at `/projects/{id}` to see it move through the
workflow.

### Backend environment variables

All optional — see `application.yml` for every default.

| Variable | Default | Purpose |
| --- | --- | --- |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/workflow_management` | JDBC URL |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | `workflow_management` | DB credentials |
| `ANTHROPIC_API_KEY` | (empty) | Enables agent execution when set |
| `ANTHROPIC_MODEL` | `claude-sonnet-4-5` | Model used for agent runs |
| `PORT` | `8080` | HTTP port |
| `FRONTEND_ORIGIN` | `http://localhost:3000` | Allowed CORS origin for the Next.js app |

Flyway seeds the status library, a default project, and a default
workflow on first boot (`V2__seed_statuses_and_default_workflow.sql`).

### Frontend environment variables (`web/.env.local`)

| Variable | Default | Purpose |
| --- | --- | --- |
| `NEXT_PUBLIC_API_BASE_URL` | `http://localhost:8080` | Backend base URL. Baked in at build time — rebuild after changing it for a production build. |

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
| `POST` | `/api/issues/{id}/sync/github` | Push the issue to its project's GitHub repo as an issue |
| `POST` | `/api/issues/{id}/sync/jira` | Push the issue to Jira (create or update the linked ticket) |
| `POST` | `/api/issues/{id}/sync/confluence` | Append the issue's latest execution summary to a Confluence page |
| `POST` | `/api/integrations/github/webhook` | Inbound: a GitHub `issues` "opened" event mirrors onto the board |
| `POST` | `/api/integrations/jira/webhook` | Inbound: `jira:issue_created` mirrors a new ticket onto the board; `jira:issue_updated` whose changelog shows a move to the configured "To Do" status assigns the agent and auto-starts the run (see below) |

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
check `/api/issues/{id}/executions` for the transcript, or watch it happen
live on the board (it polls every 4s).

## GitHub, Jira, and Confluence

Matching the design doc's own distinction: **GitHub is native** (real REST
calls against `api.github.com`), **Jira and Confluence are connected
apps** (scoped API access you trigger deliberately, not a standing
bidirectional sync).

| Direction | GitHub | Jira | Confluence |
| --- | --- | --- | --- |
| Inbound (webhook → board issue) | `issues` event, action `opened`, matched to a project by its `repoUrl` | `jira:issue_created` files a new board issue under a configured intake project/workflow; `jira:issue_updated` moving to "To Do" assigns the agent and starts the run (creating the board issue first if Jira never told us about it) | — (no natural "ticket" to mirror) |
| Outbound (board issue → external) | `POST /api/issues/{id}/sync/github` creates/updates a GitHub issue | `POST /api/issues/{id}/sync/jira` creates/updates a Jira ticket | `POST /api/issues/{id}/sync/confluence` appends a comment with the latest execution summary |

Nothing syncs automatically after the first push, and the "To Do" trigger
is the one deliberate exception: it is the orchestrator's pickup signal,
by design, while every other field stays one-way until you call a sync
endpoint again — exactly the tradeoff called out in the design doc:
Multica-style platforms give you the wiring, not an invisible, always-on
sync.

### Wiring up the Jira "To Do" trigger

1. Set `JIRA_BASE_URL`, `JIRA_EMAIL`, `JIRA_API_TOKEN`, `JIRA_PROJECT_KEY`.
2. Set `JIRA_INTAKE_PROJECT_ID` / `JIRA_INTAKE_WORKFLOW_ID` to the board
   project/workflow new Jira-originated issues should land in.
3. Set `JIRA_TODO_STATUS_NAME` if your workflow's "To Do"-equivalent
   status isn't named exactly `To Do`.
4. In Jira, add a webhook (Settings → System → Webhooks) for the "Issue
   updated" event, pointed at `POST /api/integrations/jira/webhook`. Jira
   includes the `changelog` the handler needs automatically.
5. Move a story to "To Do" in Jira — the mirrored board issue (or a new
   one, if this is Jira's first mention of it) is assigned to Claude and
   starts running. A later move back through "To Do" is ignored once the
   issue is already past its not-yet-started status, so redelivered or
   late webhooks can't restart a run that's already in flight.

### Integration environment variables

| Variable | Purpose |
| --- | --- |
| `GITHUB_TOKEN` | PAT with `repo` scope. Blank disables the GitHub connector entirely. |
| `GITHUB_WEBHOOK_SECRET` | Verifies `X-Hub-Signature-256`. Blank skips verification (fine for local testing only). |
| `GITHUB_INTAKE_PROJECT_ID` / `GITHUB_INTAKE_WORKFLOW_ID` | Fallback board project/workflow when a webhook's repo doesn't match any project's `repoUrl`. |
| `JIRA_BASE_URL` / `JIRA_EMAIL` / `JIRA_API_TOKEN` / `JIRA_PROJECT_KEY` | Jira Cloud REST API v3 credentials and the project tickets are created under. |
| `JIRA_INTAKE_PROJECT_ID` / `JIRA_INTAKE_WORKFLOW_ID` | Board project/workflow Jira webhook intake files new issues under (required for inbound Jira). |
| `JIRA_TODO_STATUS_NAME` | Exact Jira status name (default `To Do`) whose changelog transition triggers Claude pickup. |
| `CONFLUENCE_BASE_URL` / `CONFLUENCE_EMAIL` / `CONFLUENCE_API_TOKEN` | Confluence Cloud REST API credentials. |
| `CONFLUENCE_DEFAULT_PAGE_ID` | Page comments land on when an issue has no page of its own. |

Any connector left unconfigured responds with `{"status":"disabled","detail":"..."}` on its sync endpoint instead of failing — the board works fully without any of these set.

## Design doc

See the accompanying workflow design doc for how this maps onto the
original "Agentic Collaboration Workspace & Workflow Management Platform"
brief: status library, workflow stages, squads (not yet implemented here —
this is the core engine, plus Claude execution and GitHub/Jira/Confluence),
and autopilots.
