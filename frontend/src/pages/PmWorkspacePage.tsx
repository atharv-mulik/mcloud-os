import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch, apiUrl } from '../lib/api';

const SUPPLIERS = ['Zewin', 'Jason Mould', 'Hord', 'SunPe', 'ENL', 'Danke', 'Bole', 'HKWD', 'Prototek'];
const SHIPPING_METHODS = [
  'UPS Worldwide Express', 'UPS Worldwide Saver', 'FedEx International Priority',
  'FedEx International Economy', 'DHL Express Worldwide', 'Air Freight', 'Ocean Freight',
  'Customer Account Pickup', 'Ex Works',
];

export const PmWorkspacePage: React.FC<{ section?: 'release' | 'shipping' | 'quality' | 'issues' | 'comms' }> = ({
  section = 'release',
}) => {
  const { activeProject } = useProjectStore();
  const queryClient = useQueryClient();

  const { data: pmList = [] } = useQuery({
    queryKey: ['pm-projects-list'],
    queryFn: () => apiFetch<{ id: string; projectId: string; customSupplierName: string; shipmentStatus: string }[]>('/api/v1/pm/projects'),
  });

  const targetProjectId = activeProject?.id || pmList[0]?.projectId;

  const { data: ws } = useQuery({
    queryKey: ['pm-workspace', targetProjectId],
    enabled: !!targetProjectId,
    queryFn: () =>
      apiFetch<{
        pmProject: {
          customSupplierName: string;
          shipToOption: string;
          shippingMethod: string;
          shippingAccount: string;
          startDate: string;
          shipDate: string;
          pmNotes: string;
          shipmentStatus: string;
          carrier: string;
          trackingNumber: string;
          deliveryTerms: string;
          qualityStatus: string;
          inspectionPlan: string;
          complianceSpec: string;
          toleranceBaseline: string;
          pricingPackageSnapshot: Record<string, unknown>;
          zonosPackageSnapshot: Record<string, unknown>;
        };
        project: { projectCode: string };
        releaseLines: { releaseLineId: string; process: string; fileName: string; revision: string; material: string; finish: string; toolSteel: string; cavitation: number; toolingCogs: number; orderedQty: number }[];
        issues: { id: string; title: string; status: string; notes: string }[];
        stakeholders: { id: string; name: string; email: string; rights: string; primaryPmContact: boolean; ccPmContact: boolean }[];
        communications: { id: string; channel: string; subject: string; audience: string; createdAt: string }[];
      }>(`/api/v1/pm/projects/${targetProjectId}`),
  });

  const [issueTitle, setIssueTitle] = useState('');
  const [issueNotes, setIssueNotes] = useState('');

  if (!targetProjectId || !ws) {
    return (
      <AppShell moduleName="PM PUP" locationLabel="Project Management">
        <div className="bg-white border rounded-xl p-6 text-sm text-slate-600">
          No activated PM projects yet. Activate an order in Sales PUP → Order Processing first.
        </div>
      </AppShell>
    );
  }

  const pm = ws.pmProject;

  const updateRelease = async (patch: Record<string, unknown>) => {
    await apiFetch(`/api/v1/pm/projects/${targetProjectId}/release`, {
      method: 'PUT',
      body: JSON.stringify(patch),
    });
    await queryClient.invalidateQueries({ queryKey: ['pm-workspace', targetProjectId] });
  };

  return (
    <AppShell
      moduleName="PM PUP"
      locationLabel={
        section === 'shipping' ? 'Shipping & Tracking'
          : section === 'quality' ? 'Quality'
            : section === 'issues' ? 'Issue Resolution'
              : section === 'comms' ? 'Communications & Contacts'
                : 'Project Management'
      }
      routeLabel="Order / Project Workspace"
      statusLabel="Order Active"
    >
      <div className="space-y-5 text-xs">
        {/* Header & PDF Actions */}
        <div className="bg-white border rounded-xl p-5 flex flex-wrap items-center justify-between gap-3">
          <div>
            <div className="text-slate-500">Project {ws.project.projectCode}</div>
            <h1 className="text-lg font-bold text-slate-900">PM PUP — Supplier: {pm.customSupplierName}</h1>
          </div>
          <div className="flex flex-wrap gap-2">
            <a href={apiUrl(`/api/v1/pm/projects/${targetProjectId}/documents/WORK_ORDER`)} target="_blank" rel="noreferrer" className="px-3 py-1.5 rounded bg-slate-900 text-white font-medium">
              Generate WO (COGS Only)
            </a>
            <a href={apiUrl(`/api/v1/pm/projects/${targetProjectId}/documents/PACKING_SLIP`)} target="_blank" rel="noreferrer" className="px-3 py-1.5 rounded border border-slate-300 font-medium">
              Generate PS
            </a>
            <a href={apiUrl(`/api/v1/pm/projects/${targetProjectId}/documents/RELEASE_PACKAGE`)} target="_blank" rel="noreferrer" className="px-3 py-1.5 rounded bg-blue-600 text-white font-medium">
              Generate Release Package
            </a>
          </div>
        </div>

        {section === 'release' && (
          <>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4 bg-white border rounded-xl p-5">
              <div>
                <label className="block font-medium mb-1">Supplier</label>
                <select value={pm.customSupplierName} onChange={(e) => updateRelease({ customSupplierName: e.target.value })} className="w-full rounded border px-2.5 py-1.5 bg-white">
                  {SUPPLIERS.map((s) => <option key={s}>{s}</option>)}
                </select>
              </div>
              <div>
                <label className="block font-medium mb-1">Shipping Method</label>
                <select value={pm.shippingMethod} onChange={(e) => updateRelease({ shippingMethod: e.target.value })} className="w-full rounded border px-2.5 py-1.5 bg-white">
                  {SHIPPING_METHODS.map((m) => <option key={m}>{m}</option>)}
                </select>
              </div>
              <div>
                <label className="block font-medium mb-1">Start / Ship Date</label>
                <div className="flex gap-2">
                  <input type="date" defaultValue={pm.startDate} onBlur={(e) => updateRelease({ startDate: e.target.value })} className="w-1/2 rounded border px-2 py-1" />
                  <input type="date" defaultValue={pm.shipDate} onBlur={(e) => updateRelease({ shipDate: e.target.value })} className="w-1/2 rounded border px-2 py-1" />
                </div>
              </div>
              <div className="md:col-span-3">
                <label className="block font-medium mb-1">PM Notes</label>
                <input defaultValue={pm.pmNotes || ''} onBlur={(e) => updateRelease({ pmNotes: e.target.value })} placeholder="Release instructions for supplier..." className="w-full rounded border px-3 py-1.5" />
              </div>
            </div>

            <div className="bg-white border rounded-xl p-5">
              <h2 className="font-bold text-sm mb-3">Supplier Release Lines (Tooling COGS Only)</h2>
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b text-slate-500">
                    <th className="py-1.5">Process</th><th className="py-1.5">File + Rev</th><th className="py-1.5">Material / Finish</th><th className="py-1.5">Qty</th><th className="py-1.5">Tooling COGS ($)</th>
                  </tr>
                </thead>
                <tbody>
                  {ws.releaseLines.map((rl) => (
                    <tr key={rl.releaseLineId} className="border-b border-slate-100">
                      <td className="py-2">{rl.process}</td>
                      <td className="py-2">{rl.fileName} ({rl.revision})</td>
                      <td className="py-2">{rl.material} / {rl.finish}</td>
                      <td className="py-2">{rl.orderedQty}</td>
                      <td className="py-2">
                        <input
                          type="number"
                          defaultValue={rl.toolingCogs}
                          onBlur={(e) => updateRelease({ releaseLineId: rl.releaseLineId, toolingCogs: Number(e.target.value) })}
                          className="w-28 rounded border px-2 py-1"
                        />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}

        {section === 'shipping' && (
          <div className="bg-white border rounded-xl p-5 grid grid-cols-2 md:grid-cols-4 gap-4">
            <div>
              <label className="block font-medium mb-1">Shipment Status</label>
              <select
                value={pm.shipmentStatus}
                onChange={async (e) => {
                  await apiFetch(`/api/v1/pm/projects/${targetProjectId}/shipping`, { method: 'PUT', body: JSON.stringify({ shipmentStatus: e.target.value }) });
                  await queryClient.invalidateQueries({ queryKey: ['pm-workspace', targetProjectId] });
                }}
                className="w-full rounded border px-2.5 py-1.5 bg-white"
              >
                <option>Not shipped</option><option>Preparing shipment</option><option>In transit</option><option>Delivered</option>
              </select>
            </div>
            <div>
              <label className="block font-medium mb-1">Carrier</label>
              <select
                value={pm.carrier || 'UPS'}
                onChange={async (e) => {
                  await apiFetch(`/api/v1/pm/projects/${targetProjectId}/shipping`, { method: 'PUT', body: JSON.stringify({ carrier: e.target.value }) });
                  await queryClient.invalidateQueries({ queryKey: ['pm-workspace', targetProjectId] });
                }}
                className="w-full rounded border px-2.5 py-1.5 bg-white"
              >
                <option>UPS</option><option>FedEx</option><option>DHL</option><option>Customer Account</option>
              </select>
            </div>
            <div>
              <label className="block font-medium mb-1">Tracking Number</label>
              <input
                defaultValue={pm.trackingNumber || ''}
                onBlur={async (e) => {
                  await apiFetch(`/api/v1/pm/projects/${targetProjectId}/shipping`, { method: 'PUT', body: JSON.stringify({ trackingNumber: e.target.value }) });
                }}
                className="w-full rounded border px-2.5 py-1.5"
              />
            </div>
            <div>
              <label className="block font-medium mb-1">Delivery Terms</label>
              <input defaultValue={pm.deliveryTerms || 'DDP'} className="w-full rounded border px-2.5 py-1.5" readOnly />
            </div>
          </div>
        )}

        {section === 'quality' && (
          <div className="bg-white border rounded-xl p-5 grid grid-cols-2 gap-4">
            <div>
              <label className="block font-medium mb-1">Quality Status</label>
              <select
                value={pm.qualityStatus}
                onChange={async (e) => {
                  await apiFetch(`/api/v1/pm/projects/${targetProjectId}/quality`, { method: 'PUT', body: JSON.stringify({ qualityStatus: e.target.value }) });
                  await queryClient.invalidateQueries({ queryKey: ['pm-workspace', targetProjectId] });
                }}
                className="w-full rounded border px-2.5 py-1.5 bg-white"
              >
                <option>Pending</option><option>T1 In Review</option><option>FAI Approved</option><option>Production Released</option>
              </select>
            </div>
            <div>
              <label className="block font-medium mb-1">Inspection Plan</label>
              <input
                defaultValue={pm.inspectionPlan || ''}
                onBlur={async (e) => {
                  await apiFetch(`/api/v1/pm/projects/${targetProjectId}/quality`, { method: 'PUT', body: JSON.stringify({ inspectionPlan: e.target.value }) });
                }}
                className="w-full rounded border px-2.5 py-1.5"
              />
            </div>
          </div>
        )}

        {section === 'issues' && (
          <div className="bg-white border rounded-xl p-5 space-y-4">
            <h2 className="font-bold text-sm">Issue Resolution (Separate Records)</h2>
            <div className="flex gap-2">
              <input value={issueTitle} onChange={(e) => setIssueTitle(e.target.value)} placeholder="Issue Title" className="rounded border px-3 py-1.5 flex-1" />
              <input value={issueNotes} onChange={(e) => setIssueNotes(e.target.value)} placeholder="Notes" className="rounded border px-3 py-1.5 flex-1" />
              <button
                onClick={async () => {
                  if (!issueTitle.trim()) return;
                  await apiFetch(`/api/v1/pm/projects/${targetProjectId}/issues`, { method: 'POST', body: JSON.stringify({ title: issueTitle, notes: issueNotes }) });
                  setIssueTitle('');
                  setIssueNotes('');
                  await queryClient.invalidateQueries({ queryKey: ['pm-workspace', targetProjectId] });
                }}
                className="px-4 py-1.5 rounded bg-blue-600 text-white font-medium"
              >
                Log Issue
              </button>
            </div>
            <div className="space-y-2">
              {ws.issues.map((iss) => (
                <div key={iss.id} className="border rounded p-3 flex items-center justify-between">
                  <div>
                    <div className="font-semibold">{iss.title} ({iss.status})</div>
                    <div className="text-slate-500">{iss.notes}</div>
                  </div>
                  {iss.status !== 'RESOLVED' && (
                    <button
                      onClick={async () => {
                        await apiFetch(`/api/v1/pm/issues/${iss.id}`, { method: 'PATCH', body: JSON.stringify({ status: 'RESOLVED' }) });
                        await queryClient.invalidateQueries({ queryKey: ['pm-workspace', targetProjectId] });
                      }}
                      className="px-3 py-1 rounded bg-emerald-600 text-white"
                    >
                      Resolve
                    </button>
                  )}
                </div>
              ))}
            </div>
          </div>
        )}

        {section === 'comms' && (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div className="bg-white border rounded-xl p-5 space-y-2">
              <h2 className="font-bold text-sm">Contacts (Primary &amp; CC)</h2>
              {ws.stakeholders.map((s) => (
                <div key={s.id} className="border rounded p-2.5 flex items-center justify-between">
                  <div>
                    <div className="font-semibold">{s.name}</div>
                    <div className="text-slate-500">{s.email}</div>
                  </div>
                  <div className="space-x-2">
                    <button
                      onClick={async () => {
                        await apiFetch(`/api/v1/pm/projects/${targetProjectId}/contacts/${s.id}`, { method: 'PUT', body: JSON.stringify({ primaryPmContact: true }) });
                        await queryClient.invalidateQueries({ queryKey: ['pm-workspace', targetProjectId] });
                      }}
                      className={`px-2 py-1 rounded ${s.primaryPmContact ? 'bg-blue-600 text-white' : 'border'}`}
                    >
                      Primary
                    </button>
                    <button
                      onClick={async () => {
                        await apiFetch(`/api/v1/pm/projects/${targetProjectId}/contacts/${s.id}`, { method: 'PUT', body: JSON.stringify({ ccPmContact: !s.ccPmContact }) });
                        await queryClient.invalidateQueries({ queryKey: ['pm-workspace', targetProjectId] });
                      }}
                      className={`px-2 py-1 rounded ${s.ccPmContact ? 'bg-slate-900 text-white' : 'border'}`}
                    >
                      CC
                    </button>
                  </div>
                </div>
              ))}
            </div>
            <div className="bg-white border rounded-xl p-5 space-y-2">
              <h2 className="font-bold text-sm">Communication Stack</h2>
              {ws.communications.map((c) => (
                <div key={c.id} className="border-b pb-2">
                  <div className="font-semibold">{c.subject}</div>
                  <div className="text-slate-500">{c.channel} · {c.audience}</div>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </AppShell>
  );
};
