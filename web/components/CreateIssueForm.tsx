"use client";

import { useState } from "react";
import { AssigneeType } from "@/lib/api";

export function CreateIssueForm({
  onCreate,
  busy,
}: {
  onCreate: (input: { title: string; description: string; assigneeType: AssigneeType; assigneeName: string }) => void;
  busy: boolean;
}) {
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [assigneeType, setAssigneeType] = useState<AssigneeType>("AGENT");
  const [assigneeName, setAssigneeName] = useState("claude-agent");

  function submit(e: React.FormEvent) {
    e.preventDefault();
    if (!title.trim()) return;
    onCreate({ title, description, assigneeType, assigneeName });
    setTitle("");
    setDescription("");
  }

  return (
    <form onSubmit={submit} className="rounded-lg border border-line bg-surface p-4 flex flex-col gap-3">
      <input
        className="rounded-md border border-line px-3 py-2 text-sm"
        placeholder="Issue title"
        value={title}
        onChange={(e) => setTitle(e.target.value)}
        required
      />
      <textarea
        className="rounded-md border border-line px-3 py-2 text-sm"
        placeholder="Description"
        value={description}
        onChange={(e) => setDescription(e.target.value)}
        rows={2}
      />
      <div className="flex gap-2">
        <select
          className="rounded-md border border-line px-2 py-2 text-sm"
          value={assigneeType}
          onChange={(e) => setAssigneeType(e.target.value as AssigneeType)}
        >
          <option value="AGENT">Agent</option>
          <option value="MEMBER">Member</option>
          <option value="SQUAD">Squad</option>
        </select>
        <input
          className="flex-1 rounded-md border border-line px-3 py-2 text-sm"
          placeholder="Assignee name"
          value={assigneeName}
          onChange={(e) => setAssigneeName(e.target.value)}
        />
      </div>
      <button type="submit" disabled={busy} className="self-start rounded-md bg-accent text-white text-sm px-4 py-2 disabled:opacity-50">
        {busy ? "Creating…" : "Create issue in Backlog"}
      </button>
      {assigneeType === "AGENT" && (
        <p className="text-xs text-muted">
          Agent-assigned issues run through Claude automatically once moved to Todo or In Progress.
        </p>
      )}
    </form>
  );
}
