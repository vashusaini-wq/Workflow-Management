"use client";

import { useEffect, useState, useCallback } from "react";
import { useParams } from "next/navigation";
import { api, AssigneeType, Issue, IssueStatus, Project, Workflow, WorkflowStep } from "@/lib/api";
import { IssueCard } from "@/components/IssueCard";
import { IssueDetailPanel } from "@/components/IssueDetailPanel";
import { CreateIssueForm } from "@/components/CreateIssueForm";

export default function ProjectBoardPage() {
  const params = useParams<{ id: string }>();
  const projectId = params.id;

  const [project, setProject] = useState<Project | null>(null);
  const [workflow, setWorkflow] = useState<Workflow | null>(null);
  const [steps, setSteps] = useState<WorkflowStep[]>([]);
  const [statuses, setStatuses] = useState<IssueStatus[]>([]);
  const [issues, setIssues] = useState<Issue[]>([]);
  const [selected, setSelected] = useState<Issue | null>(null);
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const refreshIssues = useCallback(async () => {
    try {
      setIssues(await api.listIssues(projectId));
    } catch (e) {
      setError((e as Error).message);
    }
  }, [projectId]);

  useEffect(() => {
    let cancelled = false;
    async function load() {
      try {
        const [proj, workflows, allStatuses] = await Promise.all([
          api.getProject(projectId),
          api.listWorkflows(projectId),
          api.listStatuses(),
        ]);
        if (cancelled) return;
        setProject(proj);
        setStatuses(allStatuses);
        const wf = workflows[0] ?? null;
        setWorkflow(wf);
        if (wf) {
          setSteps(await api.getWorkflowSteps(wf.id));
        }
        await refreshIssues();
      } catch (e) {
        if (!cancelled) setError((e as Error).message);
      }
    }
    load();
    return () => {
      cancelled = true;
    };
  }, [projectId, refreshIssues]);

  // Agent runs happen async on the backend; poll so the board reflects
  // todo/in_progress -> in_review/blocked transitions without a manual refresh.
  useEffect(() => {
    const id = setInterval(refreshIssues, 4000);
    return () => clearInterval(id);
  }, [refreshIssues]);

  async function createIssue(input: { title: string; description: string; assigneeType: AssigneeType; assigneeName: string }) {
    if (!workflow || steps.length === 0) return;
    const firstStatusId = [...steps].sort((a, b) => a.position - b.position)[0].statusId;
    setCreating(true);
    try {
      await api.createIssue({
        projectId,
        workflowId: workflow.id,
        initialStatusId: firstStatusId,
        title: input.title,
        description: input.description || undefined,
        assigneeType: input.assigneeType,
        assigneeName: input.assigneeName || undefined,
      });
      await refreshIssues();
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setCreating(false);
    }
  }

  if (error) {
    return <div className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{error}</div>;
  }
  if (!project || !workflow) {
    return <p className="text-muted text-sm">Loading board…</p>;
  }

  const statusById = Object.fromEntries(statuses.map((s) => [s.id, s]));
  const orderedSteps = [...steps].sort((a, b) => a.position - b.position);

  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">{project.name}</h1>
        {project.description && <p className="text-muted text-sm mt-1">{project.description}</p>}
      </div>

      <CreateIssueForm onCreate={createIssue} busy={creating} />

      <div className="overflow-x-auto">
        <div className="flex gap-4 min-w-max pb-2">
          {orderedSteps.map((step) => {
            const status = statusById[step.statusId];
            const columnIssues = issues.filter((i) => i.statusId === step.statusId);
            return (
              <div key={step.id} className="w-64 shrink-0">
                <div className="flex items-center justify-between mb-2">
                  <h2 className="text-sm font-mono uppercase tracking-wide text-muted">{status?.name ?? step.statusId}</h2>
                  <span className="text-xs text-muted">{columnIssues.length}</span>
                </div>
                <div className="flex flex-col gap-2 min-h-[40px]">
                  {columnIssues.map((issue) => (
                    <IssueCard key={issue.id} issue={issue} onOpen={setSelected} />
                  ))}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {selected && (
        <IssueDetailPanel
          issue={selected}
          statuses={statuses}
          steps={steps}
          onClose={() => setSelected(null)}
          onTransitioned={(updated) => {
            setSelected(updated);
            refreshIssues();
          }}
        />
      )}
    </div>
  );
}
