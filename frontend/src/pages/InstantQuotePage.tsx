import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch } from '../lib/api';

export const InstantQuotePage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();
  const [requested, setRequested] = useState(false);

  const raw = sessionStorage.getItem('mcloud_last_eligibility');
  const elig = raw ? JSON.parse(raw) : { instantEstimate: { lowUsd: 5900, highUsd: 6600 } };

  const handleRequestReview = async () => {
    if (!activeProject) return;
    await apiFetch(`/api/v1/projects/${activeProject.id}/instant-quote/request-review`, { method: 'POST' });
    setRequested(true);
  };

  return (
    <AppShell
      moduleName="Customer PUP"
      locationLabel="Instant Quote"
      rfqOrigin={activeProject?.rfqOrigin || 'CUSTOMER_DRIVEN'}
      routeLabel="Instant Quote"
      purchasableStatus={requested ? 'Pending Final Engineering Review' : 'Non-purchasable'}
    >
      <div className="max-w-2xl bg-white border border-slate-200 rounded-xl p-6 shadow-sm space-y-4">
        <div className="text-xs font-semibold uppercase tracking-wider text-blue-600">Budgetary Instant Estimate</div>
        <h1 className="text-3xl font-bold text-slate-900">
          ${elig.instantEstimate.lowUsd.toLocaleString()} – ${elig.instantEstimate.highUsd.toLocaleString()}
        </h1>
        <p className="text-xs text-slate-600">
          Status: <strong>{requested ? 'Pending Final Engineering Review' : 'Non-purchasable until Final Engineering Review is complete'}</strong>.
        </p>

        {requested ? (
          <div className="rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800 p-4 text-xs">
            Final Engineering Review requested! Solutions Engineering has received your task in Sales PUP.
            <div className="mt-3">
              <button onClick={() => navigate('/customer/projects')} className="px-4 py-1.5 rounded bg-slate-900 text-white font-medium">
                View My Quotes / Projects
              </button>
            </div>
          </div>
        ) : (
          <button
            onClick={handleRequestReview}
            className="px-6 py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold"
          >
            Send for Final Engineering Review
          </button>
        )}
      </div>
    </AppShell>
  );
};
