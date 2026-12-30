export const API_BASE = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080";

export type StatusCategory = "UNSTARTED" | "STARTED" | "DONE" | "CLOSED";
export type AssigneeType = "MEMBER" | "AGENT" | "SQUAD";
export type ExecutionResult = "SUCCESS" | "FAILURE";

export interface Project {
  id: string;
  name: string;
  description: string | null;
  repoUrl: string | null;
  createdAt: string;
}

export interface IssueStatus {
  id: string;
  key: string;
  name: string;
  category: StatusCategory;
  parksAgent: boolean;
  system: boolean;
}

export interface Workflow {
  id: string;
  projectId: string;
  name: string;
}

export interface WorkflowStep {
  id: string;
  statusId: string;
  position: number;
  rejectionTargetStatusId: string | null;
}

export interface Issue {
  id: string;
  projectId: string;
  workflowId: string;
  statusId: string;
  title: string;
  description: string | null;
  assigneeType: AssigneeType;
  assigneeName: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ExecutionLog {
  id: string;
  issueId: string;
  model: string;
  prompt: string;
  output: string | null;
  status: ExecutionResult;
  error: string | null;
  durationMs: number | null;
  createdAt: string;
}

async function http<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers: { "content-type": "application/json", ...(init?.headers ?? {}) },
    cache: "no-store",
  });
  if (!res.ok) {
    const body = await res.text().catch(() => "");
    throw new Error(`${init?.method ?? "GET"} ${path} failed: ${res.status} ${body}`);
  }
  if (res.status === 204) return undefined as T;
  return res.json() as Promise<T>;
}

export const api = {
  listProjects: () => http<Project[]>("/api/projects"),
  getProject: (id: string) => http<Project>(`/api/projects/${id}`),
  createProject: (body: { name: string; description?: string; repoUrl?: string }) =>
    http<Project>("/api/projects", { method: "POST", body: JSON.stringify(body) }),

  listStatuses: () => http<IssueStatus[]>("/api/statuses"),

  listWorkflows: (projectId: string) => http<Workflow[]>(`/api/workflows?projectId=${projectId}`),
  getWorkflowSteps: (workflowId: string) => http<WorkflowStep[]>(`/api/workflows/${workflowId}/steps`),

  listIssues: (projectId: string) => http<Issue[]>(`/api/issues?projectId=${projectId}`),
  createIssue: (body: {
    projectId: string;
    workflowId: string;
    initialStatusId: string;
    title: string;
    description?: string;
    assigneeType: AssigneeType;
    assigneeName?: string;
  }) => http<Issue>("/api/issues", { method: "POST", body: JSON.stringify(body) }),
  transitionIssue: (id: string, targetStatusId: string, changedBy?: string) =>
    http<Issue>(`/api/issues/${id}/transition`, {
      method: "POST",
      body: JSON.stringify({ targetStatusId, changedBy }),
    }),
  listExecutions: (issueId: string) => http<ExecutionLog[]>(`/api/issues/${issueId}/executions`),

  syncIssueToGithub: (id: string) => http<Record<string, string>>(`/api/issues/${id}/sync/github`, { method: "POST" }),
  syncIssueToJira: (id: string) => http<Record<string, string>>(`/api/issues/${id}/sync/jira`, { method: "POST" }),
  syncIssueToConfluence: (id: string) =>
    http<Record<string, string>>(`/api/issues/${id}/sync/confluence`, { method: "POST" }),
};
