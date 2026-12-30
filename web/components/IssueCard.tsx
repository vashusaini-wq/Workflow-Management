"use client";

import { Issue } from "@/lib/api";

const ASSIGNEE_BADGE: Record<Issue["assigneeType"], string> = {
  AGENT: "bg-emerald-50 text-emerald-700 border-emerald-200",
  MEMBER: "bg-sky-50 text-sky-700 border-sky-200",
  SQUAD: "bg-amber-50 text-amber-700 border-amber-200",
};

export function IssueCard({ issue, onOpen }: { issue: Issue; onOpen: (issue: Issue) => void }) {
  return (
    <button
      onClick={() => onOpen(issue)}
      className="w-full text-left rounded-lg border border-line bg-surface p-3 hover:border-accent transition-colors"
    >
      <div className="text-sm font-medium leading-snug">{issue.title}</div>
      <div className="mt-2 flex items-center gap-2">
        <span
          className={`text-[11px] font-mono px-1.5 py-0.5 rounded border ${ASSIGNEE_BADGE[issue.assigneeType]}`}
        >
          {issue.assigneeType.toLowerCase()}
        </span>
        {issue.assigneeName && <span className="text-xs text-muted truncate">{issue.assigneeName}</span>}
      </div>
    </button>
  );
}
