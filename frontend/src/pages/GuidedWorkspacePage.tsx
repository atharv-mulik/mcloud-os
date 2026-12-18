import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch } from '../lib/api';

export const GuidedWorkspacePage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();
  const [moldType, setMoldType] = useState('2-plate');
  const [runner, setRunner] = useState('Cold');
  const [gateType, setGateType] = useState('Sub-gate');
  const [internalFinish, setInternalFinish] = useState('SPI-B2');
  const [notes, setNotes] = useState('');

  const handleSaveAndQuote = async () => {
    if (!activeProject) return;
    await apiFetch(`/api/v1/sales/projects/${activeProject.id}/guided-workspace`, {
      method: 'PUT',
      body: JSON.stringify({ moldType, runner, gateType, internalFinish, notes }),
    });
    navigate('/sales/quote-builder');
  };

  return (
    <AppShell moduleName="Sales PUP" locationLabel="Guided RFQ Workspace" rfqOrigin={activeProject?.rfqOrigin}>
      <div className="max-w-2xl bg-white border border-slate-200 rounded-xl p-6 space-y-4 text-xs">
        <h1 className="text-lg font-bold text-slate-900">Guided RFQ Engineering Workspace</h1>
        <p className="text-slate-600">SE tooling optimisation fields are stored separately from customer values.</p>
        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className="block font-medium mb-1">Mold Type</label>
            <select value={moldType} onChange={(e) => setMoldType(e.target.value)} className="w-full rounded border px-2.5 py-1.5 bg-white">
              <option>2-plate</option><option>3-plate</option><option>Hot runner</option><option>Insert mold</option><option>Overmold 2K/3K</option>
            </select>
          </div>
          <div>
            <label className="block font-medium mb-1">Runner</label>
            <select value={runner} onChange={(e) => setRunner(e.target.value)} className="w-full rounded border px-2.5 py-1.5 bg-white">
              <option>Cold</option><option>Hot</option>
            </select>
          </div>
          <div>
            <label className="block font-medium mb-1">Gate Type</label>
            <input value={gateType} onChange={(e) => setGateType(e.target.value)} className="w-full rounded border px-2.5 py-1.5" />
          </div>
          <div>
            <label className="block font-medium mb-1">Internal Surface Finish</label>
            <select value={internalFinish} onChange={(e) => setInternalFinish(e.target.value)} className="w-full rounded border px-2.5 py-1.5 bg-white">
              <option>SPI-B2</option><option>SPI-B1</option><option>SPI-A2</option><option>SPI-A1</option>
            </select>
          </div>
        </div>
        <div>
          <label className="block font-medium mb-1">Engineering Notes</label>
          <textarea rows={3} value={notes} onChange={(e) => setNotes(e.target.value)} className="w-full rounded border px-2.5 py-1.5" />
        </div>
        <button onClick={handleSaveAndQuote} className="px-5 py-2 rounded bg-blue-600 text-white font-semibold">
          Save &amp; Open Quote Builder →
        </button>
      </div>
    </AppShell>
  );
};

export const TalkToEngineerPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();
  const [notes, setNotes] = useState('');

  return (
    <AppShell moduleName="Sales PUP" locationLabel="Talk to an Engineer" rfqOrigin={activeProject?.rfqOrigin}>
      <div className="max-w-xl bg-white border border-slate-200 rounded-xl p-6 space-y-4 text-xs">
        <h1 className="text-lg font-bold text-slate-900">Talk to an Engineer</h1>
        <div>Customer Ask: <strong>{activeProject?.endUseDescription || 'Engineering process & tooling guidance'}</strong></div>
        <textarea rows={4} value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Engineering consultation notes..." className="w-full rounded border px-3 py-2" />
        <button onClick={() => navigate('/sales/quote-builder')} className="px-5 py-2 rounded bg-blue-600 text-white font-semibold">
          Convert to Quote Builder →
        </button>
      </div>
    </AppShell>
  );
};
