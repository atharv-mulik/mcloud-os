import React from 'react';
import { useNavigate } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';

interface IntakeDesignSummary {
  designId: string;
  cadCode: string;
  cadFileName: string;
  partName: string;
  partNumber: string;
  revision: string;
  dimsMm: string;
  dimsIn: string;
  matchedDrawingFileName: string | null;
  material: string;
  finish: string;
  tolerance: string;
  inspection: string;
  extractionConfidence: number | null;
}

export const CadIntakeConfirmPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();

  const raw = sessionStorage.getItem('mcloud_last_intake');
  const designs: IntakeDesignSummary[] = raw ? JSON.parse(raw) : [];

  return (
    <AppShell
      moduleName="Customer PUP"
      locationLabel="CAD Intake Confirmation"
      rfqOrigin={activeProject?.rfqOrigin || 'CUSTOMER_DRIVEN'}
      statusLabel="Intake Confirmed"
    >
      <div className="flex items-center justify-between mb-5">
        <div>
          <h1 className="text-xl font-bold text-slate-900">CAD Intake Confirmation</h1>
          <p className="text-xs text-slate-600">{designs.length} design(s) ready for requirement confirmation.</p>
        </div>
        <button
          onClick={() => navigate('/customer/requirements')}
          className="px-5 py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold"
        >
          Continue to Requirements by Design →
        </button>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {designs.map((d) => (
          <div key={d.designId} className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-2 text-xs">
            <div className="flex items-center justify-between">
              <span className="font-bold text-sm text-slate-900">{d.partName} ({d.revision})</span>
              <span className="px-2 py-0.5 rounded bg-slate-100 text-slate-700">{d.cadCode}</span>
            </div>
            <div className="text-slate-600">File: {d.cadFileName} · Part #: {d.partNumber}</div>
            <div className="text-slate-600">Dimensions: {d.dimsMm} ({d.dimsIn})</div>
            <div className="text-blue-700 font-medium">
              {d.matchedDrawingFileName ? `Drawing: ${d.matchedDrawingFileName}` : 'No PDF attached'}
            </div>
            <div className="pt-2 border-t border-slate-100 grid grid-cols-2 gap-2 text-slate-700">
              <div>Material: <strong>{d.material}</strong></div>
              <div>Finish: <strong>{d.finish}</strong></div>
              <div>Tolerance: <strong>{d.tolerance}</strong></div>
              <div>Inspection: <strong>{d.inspection}</strong></div>
            </div>
          </div>
        ))}
      </div>
    </AppShell>
  );
};
