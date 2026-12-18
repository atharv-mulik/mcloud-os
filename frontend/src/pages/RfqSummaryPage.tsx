import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch } from '../lib/api';

interface RfqSummary {
  rfqCode: string;
  projectCode: string;
  customerName: string;
  companyName: string;
  process: string;
  quotePath: string;
  partName: string;
  partNumber: string;
  revision: string;
  material: string;
  finish: string;
  tolerance: string;
  qty1: number;
  designCount: number;
  rfqOriginSource: string;
  salesReviewStatus: string;
  status: string;
}

export const RfqSummaryPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();
  const [submittedRfq, setSubmittedRfq] = useState<RfqSummary | null>(null);

  const { data: summary } = useQuery({
    queryKey: ['rfq-summary', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () => apiFetch<RfqSummary>(`/api/v1/projects/${activeProject!.id}/rfq/summary`),
  });

  const display = submittedRfq || summary;

  const handleSubmitRfq = async () => {
    if (!activeProject) return;
    const res = await apiFetch<RfqSummary>(`/api/v1/projects/${activeProject.id}/rfq/submit`, { method: 'POST' });
    setSubmittedRfq(res);
  };

  return (
    <AppShell
      moduleName="Customer PUP"
      locationLabel="Summary of RFQ"
      rfqOrigin={activeProject?.rfqOrigin || 'CUSTOMER_DRIVEN'}
      statusLabel={display?.status || 'Draft'}
    >
      {display && (
        <div className="max-w-3xl bg-white border border-slate-200 rounded-xl p-6 shadow-sm space-y-5">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <div>
              <div className="text-xs text-slate-500">RFQ ID: {display.rfqCode} · Project: {display.projectCode}</div>
              <h1 className="text-xl font-bold text-slate-900">Summary of RFQ</h1>
            </div>
            <span className="px-3 py-1 rounded-full bg-blue-50 text-blue-700 text-xs font-semibold">
              Sales Review: {display.salesReviewStatus}
            </span>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 gap-4 text-xs">
            <Info label="Customer / Company" value={`${display.customerName} · ${display.companyName}`} />
            <Info label="Process & Path" value={`${display.process} (${display.quotePath})`} />
            <Info label="Part" value={`${display.partName} (${display.partNumber} ${display.revision})`} />
            <Info label="Material / Finish" value={`${display.material} / ${display.finish}`} />
            <Info label="Tolerance / Qty 1" value={`${display.tolerance} / ${display.qty1}`} />
            <Info label="Designs / Source" value={`${display.designCount} design(s) · ${display.rfqOriginSource}`} />
          </div>

          {submittedRfq ? (
            <div className="rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800 p-4 text-xs space-y-2">
              <div><strong>RFQ Submitted ({submittedRfq.rfqCode})!</strong> Your RFQ is now in the Sales PUP Intake Queue and synced to CRM.</div>
              <div className="flex gap-2">
                <button onClick={() => navigate('/customer/projects')} className="px-4 py-1.5 rounded bg-slate-900 text-white font-medium">
                  View Quotes / Projects
                </button>
                <button onClick={() => navigate('/customer/crm-handoff')} className="px-4 py-1.5 rounded border border-slate-300 bg-white text-slate-800 font-medium">
                  View CRM Handoff
                </button>
              </div>
            </div>
          ) : (
            <div className="flex justify-end">
              <button onClick={handleSubmitRfq} className="px-6 py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold">
                Send for RFQ
              </button>
            </div>
          )}
        </div>
      )}
    </AppShell>
  );
};

function Info({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <div className="text-slate-500">{label}</div>
      <div className="font-semibold text-slate-900 mt-0.5">{value || '—'}</div>
    </div>
  );
}
