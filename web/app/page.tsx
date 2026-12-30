"use client";

import { useEffect, useState } from "react";
import { api, Project } from "@/lib/api";

export default function HomePage() {
  const [projects, setProjects] = useState<Project[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [repoUrl, setRepoUrl] = useState("");
  const [creating, setCreating] = useState(false);

  async function refresh() {
    setLoading(true);
    try {
      setProjects(await api.listProjects());
      setError(null);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    refresh();
  }, []);

  async function createProject(e: React.FormEvent) {
    e.preventDefault();
    if (!name.trim()) return;
    setCreating(true);
    try {
      await api.createProject({ name, description: description || undefined, repoUrl: repoUrl || undefined });
      setName("");
      setDescription("");
      setRepoUrl("");
      await refresh();
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setCreating(false);
    }
  }

  return (
    <div className="flex flex-col gap-10">
      <section>
        <h1 className="text-2xl font-semibold tracking-tight mb-1">Projects</h1>
        <p className="text-muted text-sm mb-6">
          Group issues under a workflow. Open a project to see its board.
        </p>

        {error && (
          <div className="mb-4 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
            {error} — is the backend running at {process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080"}?
          </div>
        )}

        {loading ? (
          <p className="text-muted text-sm">Loading…</p>
        ) : projects.length === 0 ? (
          <p className="text-muted text-sm">No projects yet — create one below.</p>
        ) : (
          <ul className="grid gap-3 sm:grid-cols-2">
            {projects.map((p) => (
              <li key={p.id}>
                <a
                  href={`/projects/${p.id}`}
                  className="block rounded-lg border border-line bg-surface p-4 hover:border-accent transition-colors"
                >
                  <div className="font-medium">{p.name}</div>
                  {p.description && <div className="text-sm text-muted mt-1">{p.description}</div>}
                  {p.repoUrl && <div className="text-xs font-mono text-muted mt-2">{p.repoUrl}</div>}
                </a>
              </li>
            ))}
          </ul>
        )}
      </section>

      <section className="max-w-md">
        <h2 className="text-sm font-mono uppercase tracking-wide text-muted mb-3">New project</h2>
        <form onSubmit={createProject} className="flex flex-col gap-3">
          <input
            className="rounded-md border border-line bg-surface px-3 py-2 text-sm"
            placeholder="Name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
          />
          <textarea
            className="rounded-md border border-line bg-surface px-3 py-2 text-sm"
            placeholder="Description (becomes agent context)"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            rows={2}
          />
          <input
            className="rounded-md border border-line bg-surface px-3 py-2 text-sm"
            placeholder="GitHub repo URL (optional)"
            value={repoUrl}
            onChange={(e) => setRepoUrl(e.target.value)}
          />
          <button
            type="submit"
            disabled={creating}
            className="self-start rounded-md bg-accent text-white text-sm px-4 py-2 disabled:opacity-50"
          >
            {creating ? "Creating…" : "Create project"}
          </button>
        </form>
      </section>
    </div>
  );
}
