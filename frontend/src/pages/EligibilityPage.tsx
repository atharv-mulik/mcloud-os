import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch } from '../lib/api';
import { CheckCircle2, AlertCircle } from 'lucide-react';

interface EvaluateResponse {
  riskScore: number;
  status: string;
  route: 'INSTANT_QUOTE' | 'DFM_LITE' | 'GUIDED_RFQ';
  confidence: string;
  checks: { label: string; met: boolean; status: string }[];
  instantEstimate: { lowUsd: number; highUsd: number };
}

export const EligibilityPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();

  const [sourcingPreference, setSourcingPreference] = useState('No preference');
  const [partWithin4x6x2, setPartWithin4x6x2] = useState(true);
  const [sideActionsCount, setSideActionsCount] = useState(0);
  const [insertsOrThreads, setInsertsOrThreads] = useState(false);
  const [result, setResult] = useState<EvaluateResponse | null>(null);

  const runEvaluation = async () => {
    if (!activeProject) return;
    const res = await apiFetch<EvaluateResponse>(`/api/v1/projects/${activeProject.id}/eligibility/evaluate`, {
      method: 'POST',
      body: JSON.stringify({
        sourcingPreference,
        partWithin4x6x2,
        sideActionsCount,
        complexSideActions: false,
        insertsOrThreads,
        goal: 'Quote',
        priority: 'Speed',
        highCosmetic: false,
        environment: 'Standard',
        compliance: 'None',
        moldType: '2-plate',
        hotRunner: false,
      }),
    });
    setResult(res);
    sessionStorage.setItem('mcloud_last_eligibility', JSON.stringify(res));
  };

  useEffect(() => {
    runEvaluation();
  }, [activeProject?.id, sourcingPreference, partWithin4x6x2, sideActionsCount, insertsOrThreads]);

  const handleContinue = () => {
    if (!result) return;
    if (result.route === 'INSTANT_QUOTE') navigate('/customer/instant-quote');
    else if (result.route === 'DFM_LITE') navigate('/customer/dfm-lite');
    else navigate('/customer/rfq-summary');
  };

  return (
    <AppShell
      moduleName="Customer PUP"
      locationLabel="Eligibility Check"
      rfqOrigin={activeProject?.rfqOrigin || 'CUSTOMER_DRIVEN'}
      routeLabel={result?.route || 'Evaluating'}
      statusLabel={result?.status || 'Checking'}
    >
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-4 text-xs">
          <h2 className="font-bold text-sm text-slate-900">Part &amp; Tooling Inputs</h2>
          <div>
            <label className="block font-medium text-slate-700 mb-1">Sourcing Preference</label>
            <select value={sourcingPreference} onChange={(e) => setSourcingPreference(e.target.value)} className="w-full rounded border border-slate-300 px-2.5 py-1.5 bg-white">
              <option>Domestic</option>
              <option>No preference</option>
              <option>Offshore</option>
            </select>
          </div>
          <label className="flex items-center gap-2">
            <input type="checkbox" checked={partWithin4x6x2} onChange={(e) => setPartWithin4x6x2(e.target.checked)} />
            <span>Part fits within 4 x 6 x 2 in</span>
          </label>
          <label className="flex items-center gap-2">
            <input type="checkbox" checked={insertsOrThreads} onChange={(e) => setInsertsOrThreads(e.target.checked)} />
            <span>Includes inserts or threads</span>
          </label>
          <div>
            <label className="block font-medium text-slate-700 mb-1">Side Actions / Sliders</label>
            <input type="number" min={0} max={6} value={sideActionsCount} onChange={(e) => setSideActionsCount(Number(e.target.value))} className="w-full rounded border border-slate-300 px-2.5 py-1.5" />
          </div>
        </div>

        <div className="lg:col-span-2 bg-white border border-slate-200 rounded-xl p-5 space-y-4">
          {result && (
            <>
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3">
                <div>
                  <div className="text-xs text-slate-500">Risk Score: {result.riskScore} · Confidence: {result.confidence}</div>
                  <h2 className="text-lg font-bold text-slate-900">{result.status}</h2>
                </div>
                <button onClick={handleContinue} className="px-5 py-2 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold">
                  Continue ({result.route.replace('_', ' ')}) →
                </button>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 text-xs">
                {result.checks.map((c) => (
                  <div key={c.label} className="flex items-center justify-between border border-slate-200 rounded-lg px-3 py-2">
                    <span className="flex items-center gap-2">
                      {c.met ? <CheckCircle2 className="h-4 w-4 text-emerald-600" /> : <AlertCircle className="h-4 w-4 text-amber-500" />}
                      {c.label}
                    </span>
                    <span className={c.met ? 'text-emerald-700 font-semibold' : 'text-amber-700 font-semibold'}>{c.status}</span>
                  </div>
                ))}
              </div>
            </>
          )}
        </div>
      </div>
    </AppShell>
  );
};
