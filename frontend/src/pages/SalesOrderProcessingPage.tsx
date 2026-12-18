import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch } from '../lib/api';

export const SalesOrderProcessingPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [poFileName, setPoFileName] = useState('Acme_PO_100245.pdf');
  const [poTextHint, setPoTextHint] = useState('PO-100245 ap@acmemed.com UPS Worldwide Express');
  const [activatedMsg, setActivatedMsg] = useState<string | null>(null);

  const { data: receipt } = useQuery({
    queryKey: ['order-receipt', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () =>
      apiFetch<{
        order: {
          id: string;
          receiptNumber: string;
          orderStatus: string;
          poNumber: string;
          invoiceEmail: string;
          shippingMethod: string;
          poExtractedFields?: Record<string, string>;
        };
        lines: { id: string; partNumber: string; toolingPrice: number; orderedQty: number }[];
      }>(`/api/v1/projects/${activeProject!.id}/orders/receipt`),
  });

  const handleExtractPo = async () => {
    if (!receipt?.order) return;
    await apiFetch(`/api/v1/sales/orders/${receipt.order.id}/po-extract`, {
      method: 'POST',
      body: JSON.stringify({ fileName: poFileName, rawTextHint: poTextHint }),
    });
    await queryClient.invalidateQueries({ queryKey: ['order-receipt', activeProject?.id] });
  };

  const handleAcceptExtracted = async () => {
    if (!receipt?.order) return;
    await apiFetch(`/api/v1/sales/orders/${receipt.order.id}/accept-extracted`, { method: 'POST' });
    await queryClient.invalidateQueries({ queryKey: ['order-receipt', activeProject?.id] });
  };

  const handleActivate = async () => {
    if (!receipt?.order) return;
    await apiFetch(`/api/v1/sales/orders/${receipt.order.id}/activate`, { method: 'POST' });
    setActivatedMsg('Order activated! Pricing & Zonos packages pushed to PM PUP and CRM updated.');
    await queryClient.invalidateQueries({ queryKey: ['order-receipt', activeProject?.id] });
  };

  return (
    <AppShell moduleName="Sales PUP" locationLabel="Order Processing" rfqOrigin={activeProject?.rfqOrigin}>
      {!receipt ? (
        <div className="bg-white border rounded-xl p-6 text-sm text-slate-600">No submitted order found for the active project.</div>
      ) : (
        <div className="max-w-4xl space-y-5 text-xs">
          <div className="bg-white border rounded-xl p-5 flex items-center justify-between">
            <div>
              <div className="text-slate-500">Order Receipt: {receipt.order.receiptNumber}</div>
              <h1 className="text-lg font-bold text-slate-900">Order Processing — Status: {receipt.order.orderStatus}</h1>
            </div>
            <button onClick={handleActivate} className="px-5 py-2 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white font-semibold">
              Activate &amp; Push to PM PUP
            </button>
          </div>

          {activatedMsg && (
            <div className="p-4 rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800 flex items-center justify-between">
              <span>{activatedMsg}</span>
              <button onClick={() => navigate('/pm/project-management')} className="px-3 py-1 rounded bg-slate-900 text-white">
                Open PM PUP →
              </button>
            </div>
          )}

          {/* PO Extraction (FR-OP-03) */}
          <div className="bg-white border rounded-xl p-5 space-y-3">
            <h2 className="font-bold text-sm text-slate-900">PO Upload &amp; AI Extraction</h2>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <input value={poFileName} onChange={(e) => setPoFileName(e.target.value)} className="rounded border px-3 py-2" placeholder="PO Filename" />
              <input value={poTextHint} onChange={(e) => setPoTextHint(e.target.value)} className="rounded border px-3 py-2" placeholder="PO Text Hint" />
            </div>
            <div className="flex gap-2">
              <button onClick={handleExtractPo} className="px-4 py-1.5 rounded bg-blue-600 text-white font-medium">Run AI PO Extraction</button>
              {receipt.order.poExtractedFields && (
                <button onClick={handleAcceptExtracted} className="px-4 py-1.5 rounded bg-slate-900 text-white font-medium">
                  Accept Extracted Fields
                </button>
              )}
            </div>
            {receipt.order.poExtractedFields && (
              <pre className="bg-slate-50 border rounded p-3 text-[11px] overflow-x-auto">
                {JSON.stringify(receipt.order.poExtractedFields, null, 2)}
              </pre>
            )}
          </div>
        </div>
      )}
    </AppShell>
  );
};
