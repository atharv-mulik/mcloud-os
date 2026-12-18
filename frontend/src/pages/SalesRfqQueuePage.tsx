import React from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { apiFetch } from '../lib/api';
import { useProjectStore, ActiveProjectSummary } from '../stores/projectStore';

interface RfqQueueRow {
  rfqId: string;
  projectId: string;
  rfqCode: string;
  projectCode: string;
  customerName: string;
  companyName: string;
  rfqOrigin: 'CUSTOMER_DRIVEN' | 'SALES_DRIVEN' | 'SALES_DRIVEN_REORDER';
  rfqOriginSource: string;
  process: string;
  quotePath: string;
  engineeringHelpRequested: boolean;
  salesReviewStatus: string;
  queueStatus: string;
}

export const SalesRfqQueuePage: React.FC = () => {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { setActiveProject } = useProjectStore();

  const { data: rows = [], isLoading } = useQuery({
    queryKey: ['sales-rfq-queue'],
    queryFn: () => apiFetch<RfqQueueRow[]>('/api/v1/sales/rfq-queue'),
  });

  const handleOpen = async (row: RfqQueueRow) => {
    const project = await apiFetch<ActiveProjectSummary>(`/api/v1/projects/${row.projectId}`);
    setActiveProject(project);
    // FR-SQ-02: Route by that row's own path
    if (row.engineeringHelpRequested) {
      navigate('/sales/talk-to-engineer');
    } else {
      navigate('/sales/guided-workspace');
    }
  };

  const handleMarkComplete = async (rfqId: string) => {
    await apiFetch(`/api/v1/sales/rfq-queue/${rfqId}/complete`, { method: 'POST' });
    await queryClient.invalidateQueries({ queryKey: ['sales-rfq-queue'] });
  };

  return (
    <AppShell moduleName="Sales PUP" locationLabel="RFQ Intake Queue" statusLabel="Quote Review Active">
      <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <div className="flex items-center justify-between mb-4">
          <h1 className="text-lg font-bold text-slate-900">Sales PUP — RFQ Intake Queue</h1>
          <button
            onClick={() => navigate('/sales/quote-builder')}
            className="px-4 py-1.5 rounded bg-slate-900 text-white text-xs font-medium"
          >
            Open Quote Builder
          </button>
        </div>

        {isLoading ? (
          <p className="text-xs text-slate-500">Loading RFQ queue...</p>
        ) : rows.length === 0 ? (
          <p className="text-sm text-slate-500 py-8 text-center">No RFQs in queue.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500">
                  <th className="py-2 pr-3">RFQ / Project</th>
                  <th className="py-2 pr-3">Customer / Company</th>
                  <th className="py-2 pr-3">Origin</th>
                  <th className="py-2 pr-3">Process / Path</th>
                  <th className="py-2 pr-3">Review</th>
                  <th className="py-2 pr-3">Queue</th>
                  <th className="py-2">Actions</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.rfqId} className="border-b border-slate-100">
                    <td className="py-2.5 pr-3 font-semibold">{r.rfqCode} ({r.projectCode})</td>
                    <td className="py-2.5 pr-3">{r.customerName} · {r.companyName}</td>
                    <td className="py-2.5 pr-3">
                      <span className={`px-2 py-0.5 rounded text-[11px] font-medium ${r.rfqOrigin === 'CUSTOMER_DRIVEN' ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'}`}>
                        {r.rfqOrigin}
                      </span>
                    </td>
                    <td className="py-2.5 pr-3">{r.process} ({r.engineeringHelpRequested ? 'Talk to Eng' : r.quotePath})</td>
                    <td className="py-2.5 pr-3">{r.salesReviewStatus}</td>
                    <td className="py-2.5 pr-3">{r.queueStatus}</td>
                    <td className="py-2.5 space-x-2">
                      <button onClick={() => handleOpen(r)} className="px-2.5 py-1 rounded bg-blue-600 text-white font-medium">
                        Open
                      </button>
                      <button onClick={() => handleMarkComplete(r.rfqId)} className="px-2.5 py-1 rounded border border-slate-300 text-slate-700 font-medium">
                        Mark Complete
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
