import React, { useEffect, useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts';
import { AppShell } from '../components/AppShell';
import { apiFetch, ApiError } from '../lib/api';
import { useProjectStore, ActiveProjectSummary } from '../stores/projectStore';

interface CrmRecord {
  id: string;
  quoteId: string;
  projectId: string | null;
  customerName: string;
  company: string;
  email: string;
  poNumber: string | null;
  process: string | null;
  status: string;
  stage: string;
  route: string;
  revenue: number;
  nextFollowUp: string | null;
  rfqOrigin: string | null;
}

interface HistoricalLine {
  orderLineId: string;
  accountId: string;
  projectId: string;
  projectCode: string;
  partNumber: string;
  designName: string;
  revision: string;
  toolingId: string;
  previousPo: string;
  previousQuoteNumber: string;
  supplierName: string;
  lastQty: number;
  lastUnitPrice: number;
}

interface ReorderCart {
  cart: { id: string; cartCode: string };
  lines: { id: string; partNumber: string; designName: string; included: boolean; qty: number; unitPrice: number; requestedShipDate: string | null }[];
  includedSubtotal: number;
}

export const CrmPage: React.FC = () => {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { setActiveProject } = useProjectStore();

  const [searchInput, setSearchInput] = useState('');
  const [debouncedQ, setDebouncedQ] = useState('');
  const [showAll, setShowAll] = useState(true);
  const [view, setView] = useState<'list' | 'kanban' | 'forecast' | 'reorder'>('list');
  const [reorderQ, setReorderQ] = useState('');
  const [cartError, setCartError] = useState<string | null>(null);

  // FR-CRM-02: 220ms debounced search
  useEffect(() => {
    const t = setTimeout(() => setDebouncedQ(searchInput), 220);
    return () => clearTimeout(t);
  }, [searchInput]);

  const { data: crmData } = useQuery({
    queryKey: ['crm-records', debouncedQ, showAll],
    queryFn: () =>
      apiFetch<{ records: CrmRecord[]; kpis: { totalRecords: number; openQuotes: number; projects: number } }>(
        `/api/v1/crm/records?q=${encodeURIComponent(debouncedQ)}&showAll=${showAll}`
      ),
  });

  const { data: forecast = [] } = useQuery({
    queryKey: ['crm-forecast'],
    queryFn: () => apiFetch<{ stage: string; count: number; revenue: number }[]>('/api/v1/crm/forecast'),
  });

  const { data: historyLines = [] } = useQuery({
    queryKey: ['reorder-history', reorderQ],
    enabled: view === 'reorder',
    queryFn: () => apiFetch<HistoricalLine[]>(`/api/v1/reorders/history?q=${encodeURIComponent(reorderQ)}`),
  });

  const { data: activeCart } = useQuery({
    queryKey: ['reorder-cart-active'],
    enabled: view === 'reorder',
    queryFn: () => apiFetch<ReorderCart | null>('/api/v1/reorders/carts/active'),
  });

  const openProject = async (rec: CrmRecord) => {
    if (!rec.projectId) return;
    const project = await apiFetch<ActiveProjectSummary>(`/api/v1/projects/${rec.projectId}`);
    setActiveProject(project);
    navigate(rec.route === 'pm' ? '/pm/project-management' : '/sales/quote-builder');
  };

  const kpis = crmData?.kpis || { totalRecords: 0, openQuotes: 0, projects: 0 };
  const records = crmData?.records || [];
  const salesStages = ['New Lead', 'Qualified', 'Quoted', 'Negotiation', 'Verbal Commit', 'Won', 'Lost'];

  return (
    <AppShell moduleName="CRM" locationLabel="Workspace" routeLabel="Account / Opportunity View" statusLabel="CRM Active">
      {/* KPI Tiles (FR-CRM-04) */}
      <div className="grid grid-cols-3 gap-4 mb-5">
        <div className="bg-white border rounded-xl p-4">
          <div className="text-xs text-slate-500">Total Records</div>
          <div className="text-2xl font-bold text-slate-900">{kpis.totalRecords}</div>
        </div>
        <div className="bg-white border rounded-xl p-4">
          <div className="text-xs text-slate-500">Open Quotes (Sales)</div>
          <div className="text-2xl font-bold text-blue-600">{kpis.openQuotes}</div>
        </div>
        <div className="bg-white border rounded-xl p-4">
          <div className="text-xs text-slate-500">Projects (PM)</div>
          <div className="text-2xl font-bold text-emerald-600">{kpis.projects}</div>
        </div>
      </div>

      {/* Controls */}
      <div className="bg-white border rounded-xl p-4 mb-5 flex flex-wrap items-center justify-between gap-3 text-xs">
        <div className="flex items-center gap-3 flex-1 min-w-[260px]">
          <input
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            placeholder="Search customer, company, email, PF#, PO#, process, status..."
            className="flex-1 rounded-md border border-slate-300 px-3 py-2"
          />
          <label className="flex items-center gap-1.5 whitespace-nowrap">
            <input type="checkbox" checked={showAll} onChange={(e) => setShowAll(e.target.checked)} />
            Show All
          </label>
        </div>
        <div className="flex gap-1.5">
          {(['list', 'kanban', 'forecast', 'reorder'] as const).map((tab) => (
            <button
              key={tab}
              onClick={() => setView(tab)}
              className={`px-3 py-1.5 rounded font-medium capitalize ${
                view === tab ? 'bg-slate-900 text-white' : 'border border-slate-300 text-slate-700'
              }`}
            >
              {tab === 'reorder' ? 'Reorder Cart' : tab}
            </button>
          ))}
        </div>
      </div>

      {view === 'list' && (
        <div className="bg-white border rounded-xl p-5 overflow-x-auto text-xs">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="border-b text-slate-500">
                <th className="py-2 pr-3">Quote / Project ID</th>
                <th className="py-2 pr-3">Customer</th>
                <th className="py-2 pr-3">Company</th>
                <th className="py-2 pr-3">PO #</th>
                <th className="py-2 pr-3">Source</th>
                <th className="py-2 pr-3">Process</th>
                <th className="py-2 pr-3">Status / Stage</th>
                <th className="py-2 pr-3">Revenue</th>
                <th className="py-2">Action</th>
              </tr>
            </thead>
            <tbody>
              {records.map((r) => (
                <tr key={r.id} className="border-b border-slate-100">
                  <td className="py-2.5 pr-3 font-semibold">{r.quoteId}</td>
                  <td className="py-2.5 pr-3">{r.customerName}</td>
                  <td className="py-2.5 pr-3">{r.company}</td>
                  <td className="py-2.5 pr-3">{r.poNumber || '—'}</td>
                  <td className="py-2.5 pr-3">{r.rfqOrigin || '—'}</td>
                  <td className="py-2.5 pr-3">{r.process || '—'}</td>
                  <td className="py-2.5 pr-3">{r.status} · {r.stage}</td>
                  <td className="py-2.5 pr-3 font-medium">${r.revenue.toLocaleString()}</td>
                  <td className="py-2.5">
                    {r.projectId && (
                      <button onClick={() => openProject(r)} className="px-2.5 py-1 rounded bg-blue-600 text-white">
                        Open {r.route === 'pm' ? 'PM' : 'Sales'}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {view === 'kanban' && (
        <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-7 gap-3 text-xs">
          {salesStages.map((stage) => {
            const col = records.filter((r) => r.stage === stage);
            return (
              <div key={stage} className="bg-slate-100 rounded-xl p-3 space-y-2">
                <div className="font-bold text-slate-800 flex justify-between">
                  <span>{stage}</span>
                  <span>{col.length}</span>
                </div>
                {col.map((r) => (
                  <div key={r.id} className="bg-white border rounded-lg p-2.5 shadow-sm">
                    <div className="font-semibold">{r.quoteId}</div>
                    <div className="text-slate-600 truncate">{r.company}</div>
                    <div className="text-blue-700 font-medium">${r.revenue.toLocaleString()}</div>
                  </div>
                ))}
              </div>
            );
          })}
        </div>
      )}

      {view === 'forecast' && (
        <div className="bg-white border rounded-xl p-5 space-y-4">
          <h2 className="font-bold text-sm text-slate-900">Sales Forecast Summary by Stage</h2>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={forecast}>
                <XAxis dataKey="stage" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="revenue" fill="#2563eb" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      {view === 'reorder' && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 text-xs">
          <div className="bg-white border rounded-xl p-5 space-y-3">
            <h2 className="font-bold text-sm text-slate-900">Historical Ordered / Shipped Lines</h2>
            <input value={reorderQ} onChange={(e) => setReorderQ(e.target.value)} placeholder="Search part #, PO#, quote #, supplier..." className="w-full rounded border px-3 py-2" />
            {cartError && <div className="p-2 rounded bg-red-50 text-red-700">{cartError}</div>}
            <div className="space-y-2 max-h-80 overflow-y-auto">
              {historyLines.map((h) => (
                <div key={h.orderLineId} className="border rounded-lg p-3 flex items-center justify-between">
                  <div>
                    <div className="font-semibold">{h.designName} ({h.partNumber} {h.revision})</div>
                    <div className="text-slate-500">PO: {h.previousPo || '—'} · Supplier: {h.supplierName} · Last: {h.lastQty} @ ${h.lastUnitPrice}</div>
                  </div>
                  <button
                    onClick={async () => {
                      setCartError(null);
                      try {
                        await apiFetch('/api/v1/reorders/carts/lines', { method: 'POST', body: JSON.stringify(h) });
                        await queryClient.invalidateQueries({ queryKey: ['reorder-cart-active'] });
                      } catch (err) {
                        setCartError(err instanceof ApiError ? err.message : 'Unable to add line.');
                      }
                    }}
                    className="px-3 py-1 rounded bg-blue-600 text-white font-medium"
                  >
                    + Add to Cart
                  </button>
                </div>
              ))}
              {historyLines.length === 0 && <p className="text-slate-500">No historical ordered lines found.</p>}
            </div>
          </div>

          <div className="bg-white border rounded-xl p-5 space-y-3">
            <h2 className="font-bold text-sm text-slate-900">
              Active Reorder Cart {activeCart ? `(${activeCart.cart.cartCode})` : ''}
            </h2>
            {activeCart ? (
              <>
                <div className="space-y-2">
                  {activeCart.lines.map((cl) => (
                    <div key={cl.id} className="border rounded p-2.5 flex flex-wrap items-center justify-between gap-2">
                      <label className="flex items-center gap-2">
                        <input
                          type="checkbox"
                          checked={cl.included}
                          onChange={async (e) => {
                            await apiFetch(`/api/v1/reorders/carts/lines/${cl.id}`, {
                              method: 'PUT',
                              body: JSON.stringify({ included: e.target.checked }),
                            });
                            await queryClient.invalidateQueries({ queryKey: ['reorder-cart-active'] });
                          }}
                        />
                        <strong>{cl.partNumber}</strong>
                      </label>
                      <div className="flex items-center gap-2">
                        <input
                          type="number"
                          defaultValue={cl.qty}
                          onBlur={async (e) => {
                            await apiFetch(`/api/v1/reorders/carts/lines/${cl.id}`, {
                              method: 'PUT',
                              body: JSON.stringify({ qty: Number(e.target.value) }),
                            });
                            await queryClient.invalidateQueries({ queryKey: ['reorder-cart-active'] });
                          }}
                          className="w-20 rounded border px-2 py-1"
                        />
                        <span>@ ${cl.unitPrice}</span>
                        <input
                          type="date"
                          defaultValue={cl.requestedShipDate || ''}
                          onBlur={async (e) => {
                            await apiFetch(`/api/v1/reorders/carts/lines/${cl.id}`, {
                              method: 'PUT',
                              body: JSON.stringify({ requestedShipDate: e.target.value || null }),
                            });
                          }}
                          className="rounded border px-2 py-1"
                        />
                      </div>
                    </div>
                  ))}
                </div>
                <div className="pt-2 border-t flex items-center justify-between">
                  <div className="font-bold text-sm">Included Subtotal: ${activeCart.includedSubtotal.toLocaleString()}</div>
                  <div className="space-x-2">
                    <button
                      onClick={async () => {
                        await apiFetch(`/api/v1/reorders/carts/${activeCart.cart.id}`, { method: 'DELETE' });
                        await queryClient.invalidateQueries({ queryKey: ['reorder-cart-active'] });
                      }}
                      className="px-3 py-1.5 rounded border text-red-600"
                    >
                      Clear
                    </button>
                    <button
                      onClick={async () => {
                        const res = await apiFetch<{ projectId: string }>(`/api/v1/reorders/carts/${activeCart.cart.id}/finalize`, { method: 'POST' });
                        const project = await apiFetch<ActiveProjectSummary>(`/api/v1/projects/${res.projectId}`);
                        setActiveProject(project);
                        navigate('/customer/place-order');
                      }}
                      className="px-4 py-1.5 rounded bg-emerald-600 text-white font-semibold"
                    >
                      Finalize Reorder →
                    </button>
                  </div>
                </div>
              </>
            ) : (
              <p className="text-slate-500">Add a historical line to start a reorder cart.</p>
            )}
          </div>
        </div>
      )}
    </AppShell>
  );
};
