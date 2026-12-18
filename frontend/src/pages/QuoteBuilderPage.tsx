import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch, apiUrl, ApiError } from '../lib/api';
import { Lock, Unlock, Plus, Trash2, FileText, Layers } from 'lucide-react';

interface QtyBreak {
  id?: string;
  breakOrder: number;
  qty: number;
  supplierCogs: number;
  marginPct: number;
  unitPrice: number;
}

interface QuoteLine {
  id: string;
  familyGroupId: string | null;
  sortOrder: number;
  includeOnPrintedQuote: boolean;
  designName: string;
  partNumber: string;
  revision: string;
  fileName: string;
  process: string;
  material: string;
  colour: string;
  finish: string;
  tolerance: string;
  hsCode: string;
  toolingStrategy: string;
  cavitation: number;
  toolNumber: string | null;
  toolSteel: string;
  leadTime: string;
  toolingSupplierCogs: number;
  toolingMarginPct: number;
  customerToolPrice: number;
  nreCost: number;
  annualVolume: number;
  moq: number;
  batchSize: number;
  zonosDdpEnabled: boolean;
  lineNotes: string | null;
  qtyBreaks: QtyBreak[];
}

interface FamilyGroup {
  id: string;
  groupCode: string;
  name: string;
  allocationMode: string;
  sharedToolCost: number;
  includeOnPrintedQuote: boolean;
}

interface QuoteWorkspace {
  quote: {
    id: string;
    quoteNumber: string;
    revision: number;
    locked: boolean;
    finalized: boolean;
    quoteDate: string;
    validTill: string;
    incoterms: string;
    paymentTerms: string;
    pricingDisplayMode: string;
    dutiesTaxesShipping: number;
    previewStatus: string;
    printStatus: string;
  };
  lines: QuoteLine[];
  familyGroups: FamilyGroup[];
  printedSubtotal: number;
  totalLandedCost: number;
  printedEntryCount: number;
  companyName: string;
  customerName: string;
  rfqOrigin: 'CUSTOMER_DRIVEN' | 'SALES_DRIVEN' | 'SALES_DRIVEN_REORDER';
  purchasableStatus: string;
}

export const QuoteBuilderPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [activeLineId, setActiveLineId] = useState<string | null>(null);
  const [compareIds, setCompareIds] = useState<string[]>([]);
  const [showCompare, setShowCompare] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { data: ws } = useQuery({
    queryKey: ['quote-workspace', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () => apiFetch<QuoteWorkspace>(`/api/v1/quotes/by-project/${activeProject!.id}`),
  });

  const activeLine = ws?.lines.find((l) => l.id === activeLineId) || ws?.lines[0];

  const updateLine = async (lineId: string, patch: Record<string, unknown>) => {
    if (!ws) return;
    setError(null);
    try {
      await apiFetch(`/api/v1/quotes/${ws.quote.id}/lines/${lineId}`, {
        method: 'PUT',
        body: JSON.stringify(patch),
      });
      await queryClient.invalidateQueries({ queryKey: ['quote-workspace', activeProject?.id] });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to update line.');
    }
  };

  const handleAddLine = async () => {
    if (!ws) return;
    setError(null);
    try {
      await apiFetch(`/api/v1/quotes/${ws.quote.id}/lines`, { method: 'POST' });
      await queryClient.invalidateQueries({ queryKey: ['quote-workspace', activeProject?.id] });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to add line.');
    }
  };

  const handleRemoveLine = async (lineId: string) => {
    if (!ws) return;
    setError(null);
    try {
      await apiFetch(`/api/v1/quotes/${ws.quote.id}/lines/${lineId}`, { method: 'DELETE' });
      await queryClient.invalidateQueries({ queryKey: ['quote-workspace', activeProject?.id] });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to remove line.');
    }
  };

  const handleCreateFamily = async () => {
    if (!ws || compareIds.length < 2) return;
    setError(null);
    try {
      await apiFetch(`/api/v1/quotes/${ws.quote.id}/family-groups`, {
        method: 'POST',
        body: JSON.stringify({ allocationMode: 'EQUAL', lineIds: compareIds }),
      });
      await queryClient.invalidateQueries({ queryKey: ['quote-workspace', activeProject?.id] });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to create family group.');
    }
  };

  const handleFinalize = async () => {
    if (!ws) return;
    await apiFetch(`/api/v1/quotes/${ws.quote.id}/finalize`, { method: 'POST' });
    await queryClient.invalidateQueries({ queryKey: ['quote-workspace', activeProject?.id] });
  };

  const handleUnlock = async () => {
    if (!ws) return;
    await apiFetch(`/api/v1/quotes/${ws.quote.id}/unlock`, { method: 'POST' });
    await queryClient.invalidateQueries({ queryKey: ['quote-workspace', activeProject?.id] });
  };

  if (!activeProject) {
    return (
      <AppShell moduleName="Sales PUP" locationLabel="Quote Builder">
        <div className="bg-white border border-slate-200 rounded-xl p-6 text-sm text-slate-600">
          Select an RFQ from the <button onClick={() => navigate('/sales/rfq-queue')} className="text-blue-600 underline">RFQ Intake Queue</button> to open Quote Builder.
        </div>
      </AppShell>
    );
  }

  return (
    <AppShell
      moduleName="Sales PUP"
      locationLabel="Quote Builder"
      rfqOrigin={ws?.rfqOrigin || activeProject.rfqOrigin}
      statusLabel={ws?.quote.finalized ? 'Finalized' : 'Editing Quote'}
      purchasableStatus={ws?.purchasableStatus || activeProject.purchasableStatus}
      revisionLabel={ws ? `Rev ${ws.quote.revision} ${ws.quote.locked ? 'Locked' : 'Editable'}` : 'Rev 1'}
    >
      {error && (
        <div className="mb-4 rounded-lg bg-red-50 border border-red-200 text-red-700 px-4 py-2.5 text-xs">
          {error}
        </div>
      )}

      {ws && (
        <div className="space-y-5">
          {/* Panel 1: Quote Header & Actions */}
          <div className="bg-white border border-slate-200 rounded-xl p-5 flex flex-wrap items-center justify-between gap-4">
            <div>
              <div className="text-xs text-slate-500">{ws.companyName} · {ws.customerName}</div>
              <h1 className="text-lg font-bold text-slate-900">
                {ws.quote.quoteNumber} · Rev {ws.quote.revision} {ws.quote.locked ? '(Locked)' : '(Editable)'}
              </h1>
            </div>
            <div className="flex flex-wrap gap-2 text-xs">
              <button onClick={() => navigate('/sales/handoff-mapping')} className="px-3 py-1.5 rounded border border-slate-300">Handoff Mapping</button>
              <button onClick={() => navigate('/sales/zonos-ddp')} className="px-3 py-1.5 rounded border border-slate-300">Zonos DDP</button>
              <a href={apiUrl(`/api/v1/quotes/${ws.quote.id}/pdf?preview=true`)} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1 px-3 py-1.5 rounded border border-slate-300">
                <FileText className="h-3.5 w-3.5" /> Preview PDF
              </a>
              <a href={apiUrl(`/api/v1/quotes/${ws.quote.id}/pdf?preview=false`)} target="_blank" rel="noreferrer" className="px-3 py-1.5 rounded bg-slate-800 text-white">
                Print / Issue PDF
              </a>
              {ws.quote.locked ? (
                <button onClick={handleUnlock} className="inline-flex items-center gap-1 px-3 py-1.5 rounded bg-amber-600 text-white font-medium">
                  <Unlock className="h-3.5 w-3.5" /> Unlock Rev {ws.quote.revision + 1}
                </button>
              ) : (
                <button onClick={handleFinalize} className="inline-flex items-center gap-1 px-4 py-1.5 rounded bg-emerald-600 text-white font-semibold">
                  <Lock className="h-3.5 w-3.5" /> Finalize Quote
                </button>
              )}
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            {/* Panel 2: Quote Lines & Family Mold */}
            <div className="lg:col-span-4 bg-white border border-slate-200 rounded-xl p-4 space-y-3">
              <div className="flex items-center justify-between text-xs">
                <span className="font-bold text-slate-900">Quote Lines ({ws.lines.length})</span>
                <div className="flex gap-1.5">
                  <button onClick={handleAddLine} className="inline-flex items-center gap-1 px-2 py-1 rounded bg-blue-600 text-white">
                    <Plus className="h-3 w-3" /> Add
                  </button>
                  <button
                    disabled={compareIds.length < 2}
                    onClick={handleCreateFamily}
                    className="inline-flex items-center gap-1 px-2 py-1 rounded border border-slate-300 disabled:opacity-40"
                  >
                    <Layers className="h-3 w-3" /> Family Mold
                  </button>
                  <button
                    disabled={compareIds.length < 2}
                    onClick={() => setShowCompare(!showCompare)}
                    className="px-2 py-1 rounded border border-slate-300 disabled:opacity-40"
                  >
                    Compare
                  </button>
                </div>
              </div>

              <div className="space-y-2">
                {ws.lines.map((l) => (
                  <div
                    key={l.id}
                    onClick={() => setActiveLineId(l.id)}
                    className={`p-2.5 rounded-lg border text-xs cursor-pointer flex items-center justify-between ${
                      activeLine?.id === l.id ? 'border-blue-600 bg-blue-50' : 'border-slate-200'
                    }`}
                  >
                    <div className="flex items-center gap-2">
                      <input
                        type="checkbox"
                        checked={compareIds.includes(l.id)}
                        onClick={(e) => e.stopPropagation()}
                        onChange={() =>
                          setCompareIds((prev) => (prev.includes(l.id) ? prev.filter((id) => id !== l.id) : [...prev, l.id]))
                        }
                      />
                      <div>
                        <div className="font-semibold">{l.designName} ({l.partNumber})</div>
                        <div className="text-[11px] text-slate-500">Tool: ${l.customerToolPrice.toLocaleString()} · {l.toolingStrategy}</div>
                      </div>
                    </div>
                    {ws.lines.length > 1 && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          handleRemoveLine(l.id);
                        }}
                        className="text-red-500 hover:text-red-700"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                ))}
              </div>

              {/* Family Groups */}
              {ws.familyGroups.length > 0 && (
                <div className="pt-3 border-t border-slate-100 space-y-2">
                  <div className="text-xs font-bold text-slate-800">Family Mold Groups</div>
                  {ws.familyGroups.map((fg) => (
                    <div key={fg.id} className="p-2 rounded bg-slate-50 border border-slate-200 text-xs flex items-center justify-between">
                      <div>
                        <div className="font-semibold">{fg.name} ({fg.groupCode})</div>
                        <div className="text-[11px] text-slate-500">${fg.sharedToolCost} · {fg.allocationMode}</div>
                      </div>
                      <button
                        onClick={async () => {
                          await apiFetch(`/api/v1/quotes/${ws.quote.id}/family-groups/${fg.id}`, { method: 'DELETE' });
                          await queryClient.invalidateQueries({ queryKey: ['quote-workspace', activeProject?.id] });
                        }}
                        className="text-red-600 text-[11px]"
                      >
                        Remove
                      </button>
                    </div>
                  ))}
                </div>
              )}

              {/* Printed Output Summary */}
              <div className="pt-3 border-t border-slate-100 text-xs space-y-1">
                <div className="font-bold text-slate-900">Printed Output Summary</div>
                <div>Entries: <strong>{ws.printedEntryCount}</strong></div>
                <div>Printed Subtotal: <strong>${ws.printedSubtotal.toLocaleString()}</strong></div>
                <div>Duties/Taxes/Shipping: <strong>${ws.quote.dutiesTaxesShipping.toLocaleString()}</strong></div>
                <div className="text-sm font-bold text-blue-700">Total Landed: ${ws.totalLandedCost.toLocaleString()}</div>
              </div>
            </div>

            {/* Panels 3-5: Active Line, Tooling Specifics, Production Breaks */}
            <div className="lg:col-span-8 space-y-5">
              {activeLine && (
                <>
                  <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-4">
                    <div className="flex items-center justify-between">
                      <h2 className="font-bold text-sm text-slate-900">Active Quote Line — {activeLine.designName}</h2>
                      <label className="flex items-center gap-1.5 text-xs">
                        <input
                          type="checkbox"
                          checked={activeLine.includeOnPrintedQuote}
                          onChange={(e) => updateLine(activeLine.id, { includeOnPrintedQuote: e.target.checked })}
                        />
                        Include on Printed Quote
                      </label>
                    </div>
                    <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
                      <NumField label="Tooling COGS ($)" value={activeLine.toolingSupplierCogs} onCommit={(v) => updateLine(activeLine.id, { toolingSupplierCogs: v })} />
                      <NumField label="Tooling Margin (%)" value={activeLine.toolingMarginPct} onCommit={(v) => updateLine(activeLine.id, { toolingMarginPct: v })} />
                      <NumField label="Customer Tool Price ($)" value={activeLine.customerToolPrice} onCommit={(v) => updateLine(activeLine.id, { customerToolPrice: v })} />
                      <TextField label="HS Code" value={activeLine.hsCode || ''} onCommit={(v) => updateLine(activeLine.id, { hsCode: v })} />
                      <TextField label="Tool Steel" value={activeLine.toolSteel || 'P20'} onCommit={(v) => updateLine(activeLine.id, { toolSteel: v })} />
                      <NumField label="Cavitation" value={activeLine.cavitation || 1} onCommit={(v) => updateLine(activeLine.id, { cavitation: v })} />
                      <NumField label="Annual Volume" value={activeLine.annualVolume || 10000} onCommit={(v) => updateLine(activeLine.id, { annualVolume: v })} />
                      <NumField label="MOQ" value={activeLine.moq || 1000} onCommit={(v) => updateLine(activeLine.id, { moq: v })} />
                    </div>
                  </div>

                  {/* Production Qty Breaks */}
                  <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-3">
                    <div className="flex items-center justify-between">
                      <h2 className="font-bold text-sm text-slate-900">Production Quantity Breaks</h2>
                      <button
                        onClick={() => {
                          const last = activeLine.qtyBreaks[activeLine.qtyBreaks.length - 1];
                          const nextCogs = last ? Math.max(0.25, Number((last.supplierCogs * 0.88).toFixed(4))) : 1.5;
                          const nextQty = last ? last.qty * 2 : 5000;
                          updateLine(activeLine.id, {
                            qtyBreaks: [...activeLine.qtyBreaks, { breakOrder: activeLine.qtyBreaks.length + 1, qty: nextQty, supplierCogs: nextCogs, marginPct: 34, unitPrice: 0 }],
                          });
                        }}
                        className="px-3 py-1 rounded bg-slate-900 text-white text-xs"
                      >
                        + Add Qty Break
                      </button>
                    </div>
                    <table className="w-full text-xs text-left">
                      <thead>
                        <tr className="border-b border-slate-200 text-slate-500">
                          <th className="py-1.5">Qty</th>
                          <th className="py-1.5">Supplier COGS ($)</th>
                          <th className="py-1.5">Margin (%)</th>
                          <th className="py-1.5">Unit Price ($)</th>
                        </tr>
                      </thead>
                      <tbody>
                        {activeLine.qtyBreaks.map((b, idx) => (
                          <tr key={idx} className="border-b border-slate-100">
                            <td className="py-1.5 pr-2">
                              <input
                                type="number"
                                defaultValue={b.qty}
                                onBlur={(e) => {
                                  const next = [...activeLine.qtyBreaks];
                                  next[idx] = { ...b, qty: Number(e.target.value) };
                                  updateLine(activeLine.id, { qtyBreaks: next });
                                }}
                                className="w-24 rounded border border-slate-300 px-2 py-1"
                              />
                            </td>
                            <td className="py-1.5 pr-2">
                              <input
                                type="number"
                                step="0.01"
                                defaultValue={b.supplierCogs}
                                onBlur={(e) => {
                                  const next = [...activeLine.qtyBreaks];
                                  next[idx] = { ...b, supplierCogs: Number(e.target.value) };
                                  updateLine(activeLine.id, { qtyBreaks: next });
                                }}
                                className="w-24 rounded border border-slate-300 px-2 py-1"
                              />
                            </td>
                            <td className="py-1.5 pr-2">
                              <input
                                type="number"
                                step="0.1"
                                defaultValue={b.marginPct}
                                onBlur={(e) => {
                                  const next = [...activeLine.qtyBreaks];
                                  next[idx] = { ...b, marginPct: Number(e.target.value) };
                                  updateLine(activeLine.id, { qtyBreaks: next });
                                }}
                                className="w-20 rounded border border-slate-300 px-2 py-1"
                              />
                            </td>
                            <td className="py-1.5 font-semibold">${b.unitPrice.toFixed(2)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </>
              )}

              {/* Comparison Mode */}
              {showCompare && compareIds.length >= 2 && (
                <div className="bg-white border border-slate-200 rounded-xl p-5 overflow-x-auto">
                  <h2 className="font-bold text-sm text-slate-900 mb-3">Line Comparison Mode</h2>
                  <table className="w-full text-xs text-left">
                    <thead>
                      <tr className="border-b">
                        <th className="py-1.5">Field</th>
                        {ws.lines.filter((l) => compareIds.includes(l.id)).map((l) => (
                          <th key={l.id} className="py-1.5">{l.designName}</th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {(['partNumber', 'material', 'finish', 'tolerance', 'toolSteel', 'customerToolPrice'] as const).map((field) => (
                        <tr key={field} className="border-b border-slate-100">
                          <td className="py-1.5 font-medium text-slate-600">{field}</td>
                          {ws.lines.filter((l) => compareIds.includes(l.id)).map((l) => (
                            <td key={l.id} className="py-1.5">{String(l[field] ?? '—')}</td>
                          ))}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </AppShell>
  );
};

function NumField({ label, value, onCommit }: { label: string; value: number; onCommit: (v: number) => void }) {
  const [val, setVal] = useState(String(value));
  return (
    <div>
      <label className="block text-[11px] text-slate-500 mb-1">{label}</label>
      <input type="number" step="0.01" value={val} onChange={(e) => setVal(e.target.value)} onBlur={() => onCommit(Number(val))} className="w-full rounded border border-slate-300 px-2.5 py-1.5" />
    </div>
  );
}

function TextField({ label, value, onCommit }: { label: string; value: string; onCommit: (v: string) => void }) {
  const [val, setVal] = useState(value);
  return (
    <div>
      <label className="block text-[11px] text-slate-500 mb-1">{label}</label>
      <input value={val} onChange={(e) => setVal(e.target.value)} onBlur={() => onCommit(val)} className="w-full rounded border border-slate-300 px-2.5 py-1.5" />
    </div>
  );
}
