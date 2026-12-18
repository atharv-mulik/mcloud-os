import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { useAuthStore } from '../stores/authStore';
import { apiFetch, ApiError } from '../lib/api';
import { Printer } from 'lucide-react';

interface DfmTopic {
  key: string;
  title: string;
  finding: string;
  recommendation: string;
}

interface DfmComment {
  id: string;
  authorName: string;
  authorRights: string;
  body: string;
  createdAt: string;
}

export const DfmLitePage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const { user } = useAuthStore();
  const queryClient = useQueryClient();
  const [selectedKey, setSelectedKey] = useState('overview');
  const [commentBody, setCommentBody] = useState('');
  const [error, setError] = useState<string | null>(null);

  const { data } = useQuery({
    queryKey: ['dfm-state', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () =>
      apiFetch<{ topics: DfmTopic[]; comments: DfmComment[] }>(`/api/v1/projects/${activeProject!.id}/dfm/state`),
  });

  const topics = data?.topics || [];
  const activeTopic = topics.find((t) => t.key === selectedKey) || topics[0];

  const handleAddComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeProject || !commentBody.trim()) return;
    setError(null);
    try {
      await apiFetch(`/api/v1/projects/${activeProject.id}/dfm/comments`, {
        method: 'POST',
        body: JSON.stringify({ body: commentBody }),
      });
      setCommentBody('');
      await queryClient.invalidateQueries({ queryKey: ['dfm-state', activeProject.id] });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to post comment.');
    }
  };

  return (
    <AppShell moduleName="Customer PUP" locationLabel="DFM Lite" rfqOrigin={activeProject?.rfqOrigin}>
      <div className="flex items-center justify-between mb-4">
        <h1 className="text-lg font-bold text-slate-900">DFM Lite — Automated Manufacturability Viewer</h1>
        <button onClick={() => window.print()} className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded border border-slate-300 text-xs font-medium bg-white">
          <Printer className="h-3.5 w-3.5" /> Print DFM
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        <aside className="lg:col-span-4 bg-white border border-slate-200 rounded-xl p-3 space-y-1 text-xs">
          {topics.map((t) => (
            <button
              key={t.key}
              onClick={() => setSelectedKey(t.key)}
              className={`w-full text-left px-3 py-2 rounded-lg font-medium ${
                activeTopic?.key === t.key ? 'bg-blue-600 text-white' : 'hover:bg-slate-100 text-slate-700'
              }`}
            >
              {t.title}
            </button>
          ))}
        </aside>

        <section className="lg:col-span-8 space-y-5">
          {activeTopic && (
            <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-3 text-xs">
              <h2 className="text-base font-bold text-slate-900">{activeTopic.title}</h2>
              <div className="p-3 rounded bg-slate-50 border border-slate-200">
                <div className="font-semibold text-slate-700">Finding</div>
                <p className="text-slate-600 mt-0.5">{activeTopic.finding}</p>
              </div>
              <div className="p-3 rounded bg-blue-50 border border-blue-200">
                <div className="font-semibold text-blue-900">Recommendation</div>
                <p className="text-blue-800 mt-0.5">{activeTopic.recommendation}</p>
              </div>
            </div>
          )}

          {/* Shared Comments (FR-STK-03) */}
          <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-3 text-xs">
            <h3 className="font-bold text-sm text-slate-900">Shared Stakeholder Comments</h3>
            {error && <div className="text-red-600">{error}</div>}
            <div className="space-y-2 max-h-48 overflow-y-auto">
              {(data?.comments || []).map((c) => (
                <div key={c.id} className="border-b border-slate-100 pb-2">
                  <strong>{c.authorName}</strong> <span className="text-slate-400">({c.authorRights})</span>
                  <p className="text-slate-700 mt-0.5">{c.body}</p>
                </div>
              ))}
            </div>
            {user?.role !== 'CUSTOMER_APPROVER' && (
              <form onSubmit={handleAddComment} className="flex gap-2">
                <input value={commentBody} onChange={(e) => setCommentBody(e.target.value)} placeholder="Add engineering or review comment..." className="flex-1 rounded border border-slate-300 px-3 py-1.5" />
                <button type="submit" className="px-4 py-1.5 rounded bg-slate-900 text-white font-medium">Post</button>
              </form>
            )}
          </div>
        </section>
      </div>
    </AppShell>
  );
};
