import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { useAuthStore } from '../stores/authStore';
import { apiFetch, ApiError } from '../lib/api';

interface FinalDfm {
  supplierName?: string;
  fileName?: string;
  uploadedAt?: string;
  accepted: boolean;
}

export const FinalDfmPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const { user } = useAuthStore();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [supplierName, setSupplierName] = useState('Hord');
  const [fileName, setFileName] = useState('Final_DFM_Report_RevA.pdf');
  const [error, setError] = useState<string | null>(null);

  const isStaff = user && ['SALES_ENGINEER', 'ADMIN'].includes(user.role);

  const { data } = useQuery({
    queryKey: ['dfm-state', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () =>
      apiFetch<{ finalDfm: FinalDfm; purchasableStatus: string }>(`/api/v1/projects/${activeProject!.id}/dfm/state`),
  });

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeProject) return;
    await apiFetch(`/api/v1/projects/${activeProject.id}/dfm/final/upload`, {
      method: 'POST',
      body: JSON.stringify({ supplierName, fileName }),
    });
    await queryClient.invalidateQueries({ queryKey: ['dfm-state', activeProject.id] });
  };

  const handleAccept = async () => {
    if (!activeProject) return;
    setError(null);
    try {
      await apiFetch(`/api/v1/projects/${activeProject.id}/dfm/final/accept`, { method: 'POST' });
      await queryClient.invalidateQueries({ queryKey: ['dfm-state', activeProject.id] });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to accept Final DFM.');
    }
  };

  const dfm = data?.finalDfm;

  return (
    <AppShell
      moduleName={isStaff ? 'Sales PUP' : 'Customer PUP'}
      locationLabel="Final DFM Review"
      rfqOrigin={activeProject?.rfqOrigin}
      purchasableStatus={data?.purchasableStatus || activeProject?.purchasableStatus}
    >
      <div className="max-w-3xl space-y-5">
        {isStaff && (
          <form onSubmit={handleUpload} className="bg-white border border-slate-200 rounded-xl p-5 space-y-3 text-xs">
            <h2 className="font-bold text-sm text-slate-900">Solutions Engineering — Upload Awarded Supplier Final DFM</h2>
            <div className="grid grid-cols-2 gap-3">
              <input value={supplierName} onChange={(e) => setSupplierName(e.target.value)} placeholder="Supplier Name" className="rounded border px-3 py-2" />
              <input value={fileName} onChange={(e) => setFileName(e.target.value)} placeholder="Final DFM PDF Filename" className="rounded border px-3 py-2" />
            </div>
            <button type="submit" className="px-4 py-2 rounded bg-slate-900 text-white font-semibold">Upload &amp; Link Final DFM</button>
          </form>
        )}

        <div className="bg-white border border-slate-200 rounded-xl p-6 space-y-4 text-xs">
          <h1 className="text-lg font-bold text-slate-900">Final DFM Review</h1>
          {error && <div className="p-2.5 rounded bg-red-50 text-red-700">{error}</div>}

          {!dfm?.fileName ? (
            <div className="p-4 rounded-lg bg-amber-50 border border-amber-200 text-amber-800">
              Final DFM has not yet been uploaded by Solutions Engineering.
            </div>
          ) : (
            <div className="p-4 rounded-lg bg-slate-50 border border-slate-200 space-y-1">
              <div>File: <strong>{dfm.fileName}</strong></div>
              <div>Awarded Supplier: <strong>{dfm.supplierName}</strong></div>
              <div>Status: <strong>{dfm.accepted ? 'Accepted' : 'Pending Customer Acceptance'}</strong></div>
            </div>
          )}

          <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
            <label className="flex items-center gap-2 font-medium cursor-pointer">
              <input
                type="checkbox"
                checked={!!dfm?.accepted}
                disabled={!dfm?.fileName || !!dfm?.accepted}
                onChange={handleAccept}
              />
              <span>I accept this Final DFM for tooling release</span>
            </label>

            <button
              disabled={!dfm?.accepted}
              onClick={() => navigate('/customer/place-order')}
              className="px-5 py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 disabled:opacity-40 text-white font-semibold"
            >
              Proceed to Checkout →
            </button>
          </div>
        </div>
      </div>
    </AppShell>
  );
};
