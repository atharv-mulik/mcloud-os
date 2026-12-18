import React from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch } from '../lib/api';

export const ZonosDdpPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const queryClient = useQueryClient();

  const { data: ws } = useQuery({
    queryKey: ['quote-workspace', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () => apiFetch<{ quote: { id: string; quoteNumber: string }; zonosPackage: { mode: string; confidence: string; totalAdders: number; lineBreakdown: Record<string, unknown>[] } | null }>(`/api/v1/quotes/by-project/${activeProject!.id}`),
  });

  const handleRecalc = async () => {
    if (!ws) return;
    await apiFetch(`/api/v1/quotes/${ws.quote.id}/zonos/calculate`, { method: 'POST' });
    await queryClient.invalidateQueries({ queryKey: ['quote-workspace', activeProject?.id] });
  };

  const zonos = ws?.zonosPackage;

  return (
    <AppShell moduleName="Sales PUP" locationLabel="Zonos DDP" rfqOrigin={activeProject?.rfqOrigin}>
      <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-lg font-bold text-slate-900">Zonos DDP Landed Cost</h1>
            <p className="text-xs text-slate-500">
              Mode: {zonos?.mode || 'Mock calculation only'} · Confidence: <strong>{zonos?.confidence || 'Low'}</strong>
            </p>
          </div>
          <button onClick={handleRecalc} className="px-4 py-2 rounded bg-blue-600 text-white text-xs font-semibold">
            Recalculate Zonos DDP
          </button>
        </div>

        <div className="text-2xl font-bold text-slate-900">
          Total Landed Adders: ${(zonos?.totalAdders ?? 0).toLocaleString()}
        </div>

        <div className="space-y-2 text-xs">
          {(zonos?.lineBreakdown || []).map((b, i) => (
            <div key={i} className="border rounded-lg p-3 flex flex-wrap justify-between gap-2">
              <span className="font-semibold">{String(b.partNumber)} (HS {String(b.hsCode)})</span>
              <span>Duty: ${String(b.duty)} · Tariff: ${String(b.tariff)} · Customs: ${String(b.customs)} · Shipping: ${String(b.shipping)}</span>
              <span className="font-bold">Line Total: ${String(b.lineTotal)}</span>
            </div>
          ))}
        </div>
      </div>
    </AppShell>
  );
};
