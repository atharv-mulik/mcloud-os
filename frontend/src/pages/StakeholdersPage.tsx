import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch } from '../lib/api';

interface Stakeholder {
  id: string;
  name: string;
  email: string;
  role: string;
  rights: string;
}

export const StakeholdersPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const queryClient = useQueryClient();

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [role, setRole] = useState('Engineering');
  const [rights, setRights] = useState('EDITOR');
  const [notice, setNotice] = useState<string | null>(null);

  const { data } = useQuery({
    queryKey: ['dfm-state', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () => apiFetch<{ stakeholders: Stakeholder[] }>(`/api/v1/projects/${activeProject!.id}/dfm/state`),
  });

  const handleInvite = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeProject) return;
    await apiFetch(`/api/v1/projects/${activeProject.id}/stakeholders`, {
      method: 'POST',
      body: JSON.stringify({ name, email, role, rights }),
    });
    setName('');
    setEmail('');
    setNotice('Stakeholder invited and email logged.');
    await queryClient.invalidateQueries({ queryKey: ['dfm-state', activeProject.id] });
  };

  const handleEmailAll = async () => {
    if (!activeProject) return;
    await apiFetch(`/api/v1/projects/${activeProject.id}/stakeholders/email-all`, {
      method: 'POST',
      body: JSON.stringify({ subject: 'MCLOUD DFM Review Ready', body: 'Please review the DFM and quote.' }),
    });
    setNotice('Email sent to all stakeholders and logged.');
  };

  return (
    <AppShell moduleName="Customer PUP" locationLabel="Manage Stakeholders" rfqOrigin={activeProject?.rfqOrigin}>
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <form onSubmit={handleInvite} className="bg-white border border-slate-200 rounded-xl p-5 space-y-3 text-xs">
          <h2 className="font-bold text-sm text-slate-900">Invite Stakeholder</h2>
          {notice && <div className="p-2 rounded bg-emerald-50 text-emerald-800">{notice}</div>}
          <input required value={name} onChange={(e) => setName(e.target.value)} placeholder="Full Name" className="w-full rounded border px-3 py-2" />
          <input required type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Work Email" className="w-full rounded border px-3 py-2" />
          <input value={role} onChange={(e) => setRole(e.target.value)} placeholder="Role (Engineering, Purchasing...)" className="w-full rounded border px-3 py-2" />
          <select value={rights} onChange={(e) => setRights(e.target.value)} className="w-full rounded border px-3 py-2 bg-white">
            <option value="EDITOR">Editor (comment, edit &amp; approve)</option>
            <option value="APPROVER">Approver (approve Final DFM only)</option>
          </select>
          <button type="submit" className="w-full rounded bg-blue-600 text-white py-2 font-semibold">Invite Stakeholder</button>
        </form>

        <div className="lg:col-span-2 bg-white border border-slate-200 rounded-xl p-5 space-y-4 text-xs">
          <div className="flex items-center justify-between">
            <h2 className="font-bold text-sm text-slate-900">Stakeholders ({data?.stakeholders.length || 0})</h2>
            <button onClick={handleEmailAll} className="px-3 py-1.5 rounded bg-slate-900 text-white font-medium">
              Email All Stakeholders
            </button>
          </div>
          <div className="space-y-2">
            {(data?.stakeholders || []).map((s) => (
              <div key={s.id} className="border rounded-lg p-3 flex items-center justify-between">
                <div>
                  <div className="font-semibold">{s.name} ({s.rights})</div>
                  <div className="text-slate-500">{s.email} · {s.role}</div>
                </div>
                <button
                  onClick={async () => {
                    await apiFetch(`/api/v1/projects/${activeProject!.id}/stakeholders/${s.id}`, { method: 'DELETE' });
                    await queryClient.invalidateQueries({ queryKey: ['dfm-state', activeProject?.id] });
                  }}
                  className="text-red-600 hover:underline"
                >
                  Remove
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>
    </AppShell>
  );
};
