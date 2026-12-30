"use client";

import { useEffect, useState } from "react";
import { api, ExecutionLog, Issue, IssueStatus, WorkflowStep } from "@/lib/api";

export function IssueDetailPanel({
  issue,
  statuses,
  steps,
  onClose,
  onTransitioned,
}: {
  issue: Issue;
  statuses: IssueStatus[];
  steps: WorkflowStep[];
  onClose: () => void;
  onTransitioned: (updated: Issue) => void;
}) {
  const [executions, setExecutions] = useState<ExecutionLog[]>([]);
  const [targetStatusId, setTargetStatusId] = useState("");
  const [busy, setBusy] = useState(false);
  const [syncResult, setSyncResult] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const statusById = Object.fromEntries(statuses.map((s) => [s.id, s]));
  const currentStatus = statusById[issue.statusId];
  const stepOptions = steps
    .map((s) => statusById[s.statusId])
    .filter((s): s is IssueStatus => !!s && s.id !== issue.statusId);

  useEffect(() => {
    setSyncResult(null);
    setError(null);
    api
      .listExecutions(issue.id)
      .then(setExecutions)
      .catch((e) => setError((e as Error).message));
  }, [issue.id]);

  async function transition() {
    if (!targetStatusId) return;
    setBusy(true);
    setError(null);
    try {
      const updated = await api.transitionIssue(issue.id, targetStatusId, "user");
      onTransitioned(updated);
      setTargetStatusId("");
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function sync(kind: "github" | "jira" | "confluence") {
    setBusy(true);
    setSyncResult(null);
    setError(null);
    try {
      const fn = kind === "github" ? api.syncIssueToGithub : kind === "jira" ? api.syncIssueToJira : api.syncIssueToConfluence;
      const result = await fn(issue.id);
      setSyncResult(`${kind}: ${JSON.stringify(result)}`);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="fixed inset-0 bg-black/20 flex justify-end z-20" onClick={onClose}>
      <div
        className="h-full w-full max-w-md bg-surface border-l border-line p-5 overflow-y-auto"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-3">
          <h2 className="text-lg font-semibold leading-snug">{issue.title}</h2>
          <button onClick={onClose} className="text-muted text-sm shrink-0">
            Close
          </button>
        </div>

        <div className="mt-2 text-xs font-mono text-muted">
          {currentStatus?.name ?? issue.statusId} · {issue.assigneeType.toLowerCase()}
          {issue.assigneeName ? ` · ${issue.assigneeName}` : ""}
        </div>

        {issue.description && <p className="mt-4 text-sm text-ink/90 whitespace-pre-wrap">{issue.description}</p>}

        {error && <div className="mt-4 rounded-md bg-red-50 border border-red-200 text-red-700 text-sm px-3 py-2">{error}</div>}

        <div className="mt-6">
          <h3 className="text-xs font-mono uppercase tracking-wide text-muted mb-2">Move to</h3>
          <div className="flex gap-2">
            <select
              className="flex-1 rounded-md border border-line bg-surface px-2 py-1.5 text-sm"
              value={targetStatusId}
              onChange={(e) => setTargetStatusId(e.target.value)}
            >
              <option value="">Select status…</option>
              {stepOptions.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name}
                </option>
              ))}
            </select>
            <button
              onClick={transition}
              disabled={!targetStatusId || busy}
              className="rounded-md bg-accent text-white text-sm px-3 py-1.5 disabled:opacity-50"
            >
              Move
            </button>
          </div>
        </div>

        <div className="mt-6">
          <h3 className="text-xs font-mono uppercase tracking-wide text-muted mb-2">External sync</h3>
          <div className="flex flex-wrap gap-2">
            <button onClick={() => sync("github")} disabled={busy} className="rounded-md border border-line text-sm px-3 py-1.5">
              Push to GitHub
            </button>
            <button onClick={() => sync("jira")} disabled={busy} className="rounded-md border border-line text-sm px-3 py-1.5">
              Push to Jira
            </button>
            <button onClick={() => sync("confluence")} disabled={busy} className="rounded-md border border-line text-sm px-3 py-1.5">
              Append to Confluence
            </button>
          </div>
          {syncResult && <div className="mt-2 text-xs font-mono text-muted break-all">{syncResult}</div>}
        </div>

        <div className="mt-6">
          <h3 className="text-xs font-mono uppercase tracking-wide text-muted mb-2">Claude execution log</h3>
          {executions.length === 0 ? (
            <p className="text-sm text-muted">No runs yet.</p>
          ) : (
            <ul className="flex flex-col gap-3">
              {executions.map((e) => (
                <li key={e.id} className="rounded-md border border-line p-3">
                  <div className="flex items-center justify-between text-xs font-mono text-muted">
                    <span>{e.model}</span>
                    <span className={e.status === "SUCCESS" ? "text-emerald-700" : "text-red-700"}>{e.status}</span>
                  </div>
                  <p className="mt-2 text-sm whitespace-pre-wrap">{e.output ?? e.error}</p>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  );
}
