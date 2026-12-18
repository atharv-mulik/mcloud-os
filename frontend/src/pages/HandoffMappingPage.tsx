import React, { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch } from '../lib/api';

interface OverrideEntry {
  id: string;
  fieldName: string;
  priorValue: string;
  newValue: string;
  actorName: string;
  createdAt: string;
}

export const HandoffMappingPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const queryClient = useQueryClient();
  const [fieldName, setFieldName] = useState('material');
  const [newValue, setNewValue] = useState('');

  const { data } = useQuery({
    queryKey: ['handoff-mapping', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () =>
      apiFetch<{ designs: { id: string; partName: string; material: string; finish: string; tolerance: string; sourceMap: Record<string, string> }[]; overrides: OverrideEntry[] }>(
        `/api/v1/sales/projects/${activeProject!.id}/handoff-mapping`
      ),
  });

  const designs = data?.designs || [];
  const overrides = data?.overrides || [];

  const handleOverride = async (designId: string) => {
    if (!activeProject || !newValue.trim()) return;
    await apiFetch(`/api/v1/sales/projects/${activeProject.id}/handoff-override`, {
      method: 'POST',
      body: JSON.stringify({ designRequirementId: designId, fieldName, newValue }),
    });
    setNewValue('');
    await queryClient.invalidateQueries({ queryKey: ['handoff-mapping', activeProject.id] });
  };

  return (
    <AppShell moduleName="Sales PUP" locationLabel="Quote Handoff Mapping" rfqOrigin={activeProject?.rfqOrigin}>
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-4 text-xs">
          <h2 className="font-bold text-sm text-slate-900">Design Values &amp; Source Tags</h2>
          {designs.map((d) => (
            <div key={d.id} className="border rounded-lg p-3 space-y-2">
              <div className="font-semibold text-sm">{d.partName}</div>
              <div>Material: <strong>{d.material}</strong> <span className="text-blue-600">[{d.sourceMap?.material || 'CUSTOMER_CONFIRMED'}]</span></div>
              <div>Finish: <strong>{d.finish}</strong> <span className="text-blue-600">[{d.sourceMap?.finish || 'CUSTOMER_CONFIRMED'}]</span></div>
              <div>Tolerance: <strong>{d.tolerance}</strong> <span className="text-blue-600">[{d.sourceMap?.tolerance || 'CUSTOMER_CONFIRMED'}]</span></div>
              <div className="flex gap-2 pt-2">
                <select value={fieldName} onChange={(e) => setFieldName(e.target.value)} className="rounded border px-2 py-1">
                  <option value="material">Material</option>
                  <option value="finish">Finish</option>
                  <option value="tolerance">Tolerance</option>
                  <option value="inspection">Inspection</option>
                </select>
                <input value={newValue} onChange={(e) => setNewValue(e.target.value)} placeholder="SE override value" className="flex-1 rounded border px-2 py-1" />
                <button onClick={() => handleOverride(d.id)} className="px-3 py-1 rounded bg-slate-900 text-white">Override</button>
              </div>
            </div>
          ))}
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-3 text-xs">
          <h2 className="font-bold text-sm text-slate-900">Solutions Engineering Override History</h2>
          {overrides.map((o) => (
            <div key={o.id} className="border-b border-slate-100 pb-2">
              <strong>{o.actorName}</strong> updated <strong>{o.fieldName}</strong> from <em>{o.priorValue || '—'}</em> to <em>{o.newValue}</em>
              <div className="text-[11px] text-slate-400">{new Date(o.createdAt).toLocaleString()}</div>
            </div>
          ))}
          {overrides.length === 0 && <p className="text-slate-500">No overrides recorded yet.</p>}
        </div>
      </div>
    </AppShell>
  );
};
