import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { apiFetch } from '../lib/api';
import { useProjectStore, ActiveProjectSummary } from '../stores/projectStore';

interface CustomerProjectRow {
  projectId: string;
  rfqCode: string;
  projectCode: string;
  rfqOrigin: string;
  process: string;
  quotePath: string;
  salesReviewStatus: string;
  status: string;
  flowStage: string;
}

export const CustomerProjectsPage: React.FC = () => {
  const navigate = useNavigate();
  const { setActiveProject } = useProjectStore();

  const { data: rows = [], isLoading } = useQuery({
    queryKey: ['my-rfqs'],
    queryFn: () => apiFetch<CustomerProjectRow[]>('/api/v1/rfqs/mine'),
  });

  const handleOpen = async (projectId: string) => {
    const project = await apiFetch<ActiveProjectSummary>(`/api/v1/projects/${projectId}`);
    setActiveProject(project);
    navigate('/customer/rfq-summary');
  };

  return (
    <AppShell moduleName="Customer PUP" locationLabel="Customer Quotes / Projects">
      <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h1 className="text-lg font-bold text-slate-900 mb-4">Customer Quotes / Projects</h1>
        {isLoading ? (
          <p className="text-xs text-slate-500">Loading RFQs...</p>
        ) : rows.length === 0 ? (
          <p className="text-sm text-slate-500 py-8 text-center">No RFQs submitted yet.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500">
                  <th className="py-2 pr-3">RFQ / Project</th>
                  <th className="py-2 pr-3">Source</th>
                  <th className="py-2 pr-3">Process</th>
                  <th className="py-2 pr-3">Path</th>
                  <th className="py-2 pr-3">Sales Review</th>
                  <th className="py-2 pr-3">Status</th>
                  <th className="py-2">Action</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.projectId} className="border-b border-slate-100">
                    <td className="py-2.5 pr-3 font-semibold">{r.rfqCode} ({r.projectCode})</td>
                    <td className="py-2.5 pr-3">{r.rfqOrigin}</td>
                    <td className="py-2.5 pr-3">{r.process}</td>
                    <td className="py-2.5 pr-3">{r.quotePath}</td>
                    <td className="py-2.5 pr-3">{r.salesReviewStatus}</td>
                    <td className="py-2.5 pr-3">{r.status}</td>
                    <td className="py-2.5">
                      <button onClick={() => handleOpen(r.projectId)} className="px-3 py-1 rounded bg-blue-600 text-white font-medium">
                        Open
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </AppShell>
  );
};
