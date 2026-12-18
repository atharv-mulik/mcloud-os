import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch } from '../lib/api';

const MATERIALS = ['ABS', 'PC/ABS', 'PC', 'PP', 'Nylon', 'Nylon+GF', 'POM', 'HDPE', 'PBT', 'TPE', 'Custom'];
const COLOURS = ['Black', 'White', 'Natural', 'Clear', 'Custom'];
const FINISHES = ['SPI-C3', 'SPI-B3', 'SPI-B2', 'SPI-B1', 'SPI-A3', 'SPI-A2', 'SPI-A1', 'Custom'];
const TOLERANCES = ['Standard', 'Tight', 'ISO 20457', 'GD&T / Custom'];
const INSPECTIONS = ['Visual Inspection', 'Dimensional to Drawing', 'First Article Inspection', 'PPAP Level 3', 'CMM Inspection', 'Custom'];
const TOOL_LIVES = ['< 10k Parts', '< 50k Parts', '< 100k Parts', '< 500k Parts'];
const LEAD_TIMES = ['3-4 weeks for T1', 'Expedited', 'Extended / flexible'];

export interface DesignRequirementItem {
  id: string;
  partName: string;
  partNumber: string;
  revision: string;
  material: string;
  materialGrade: string | null;
  colour: string;
  pmsCode: string | null;
  finish: string;
  customFinish: string | null;
  tolerance: string;
  criticalDimensions: string | null;
  inspection: string;
  customInspection: string | null;
  inspectionNotes: string | null;
  toolLife: string;
  familyMoldAllowed: boolean;
  gatingRestrictions: string | null;
  leadTime: string;
  qty1: number;
  qty2: number;
  qty3: number;
  sourceMap: Record<string, string>;
}

export const RequirementsPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const { data: designs = [] } = useQuery({
    queryKey: ['requirements', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () => apiFetch<DesignRequirementItem[]>(`/api/v1/projects/${activeProject!.id}/requirements`),
  });

  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [activeId, setActiveId] = useState<string | null>(null);
  const [shared, setShared] = useState({
    material: 'ABS',
    colour: 'Black',
    finish: 'SPI-B2',
    tolerance: 'Standard',
    toolLife: '< 10k Parts',
    familyMoldAllowed: false,
    leadTime: '3-4 weeks for T1',
    qty1: 1000,
    qty2: 2500,
    qty3: 10000,
  });

  useEffect(() => {
    if (designs.length > 0 && !activeId) {
      setActiveId(designs[0].id);
      setSelectedIds(designs.map((d) => d.id));
    }
  }, [designs, activeId]);

  const activeDesign = designs.find((d) => d.id === activeId) || designs[0];

  const handleApplyShared = async (targetIds?: string[]) => {
    if (!activeProject) return;
    await apiFetch(`/api/v1/projects/${activeProject.id}/requirements/apply-shared`, {
      method: 'POST',
      body: JSON.stringify({ ...shared, targetDesignIds: targetIds }),
    });
    await queryClient.invalidateQueries({ queryKey: ['requirements', activeProject.id] });
  };

  const handleUpdateActive = async (patch: Partial<DesignRequirementItem>) => {
    if (!activeProject || !activeDesign) return;
    await apiFetch(`/api/v1/projects/${activeProject.id}/requirements/${activeDesign.id}`, {
      method: 'PUT',
      body: JSON.stringify(patch),
    });
    await queryClient.invalidateQueries({ queryKey: ['requirements', activeProject.id] });
  };

  const handleContinue = () => {
    if (activeProject?.quotePath === 'INSTANT') {
      navigate('/customer/eligibility');
    } else {
      navigate('/customer/rfq-summary');
    }
  };

  return (
    <AppShell
      moduleName="Customer PUP"
      locationLabel="Requirements by Design"
      rfqOrigin={activeProject?.rfqOrigin || 'CUSTOMER_DRIVEN'}
      routeLabel={activeProject?.quotePath === 'INSTANT' ? 'Instant Quote' : 'Guided RFQ'}
    >
      {/* Shared Defaults (FR-REQ-01) */}
      <section className="bg-white border border-slate-200 rounded-xl p-5 mb-5">
        <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
          <h2 className="font-bold text-sm text-slate-900">Shared Program Defaults</h2>
          <button
            type="button"
            onClick={() => handleApplyShared()}
            className="px-4 py-1.5 rounded bg-slate-900 hover:bg-slate-800 text-white text-xs font-medium"
          >
            Apply Shared Defaults to All
          </button>
        </div>
        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-6 gap-3 text-xs">
          <Select label="Material" value={shared.material} options={MATERIALS} onChange={(v) => setShared({ ...shared, material: v })} />
          <Select label="Colour" value={shared.colour} options={COLOURS} onChange={(v) => setShared({ ...shared, colour: v })} />
          <Select label="Finish" value={shared.finish} options={FINISHES} onChange={(v) => setShared({ ...shared, finish: v })} />
          <Select label="Tolerance" value={shared.tolerance} options={TOLERANCES} onChange={(v) => setShared({ ...shared, tolerance: v })} />
          <Select label="Tool Life" value={shared.toolLife} options={TOOL_LIVES} onChange={(v) => setShared({ ...shared, toolLife: v })} />
          <Select label="Lead Time" value={shared.leadTime} options={LEAD_TIMES} onChange={(v) => setShared({ ...shared, leadTime: v })} />
        </div>
      </section>

      <div className="grid grid-cols-1 lg:grid-cols-4 gap-5">
        {/* Design List (FR-REQ-02) */}
        <aside className="bg-white border border-slate-200 rounded-xl p-4 space-y-3">
          <div className="flex items-center justify-between text-xs">
            <span className="font-bold text-slate-900">Designs ({designs.length})</span>
            <div className="space-x-2 text-blue-600">
              <button type="button" onClick={() => setSelectedIds(designs.map((d) => d.id))}>All</button>
              <button type="button" onClick={() => setSelectedIds([])}>Clear</button>
            </div>
          </div>
          <div className="space-y-2">
            {designs.map((d) => (
              <div
                key={d.id}
                onClick={() => setActiveId(d.id)}
                className={`p-2.5 rounded-lg border text-xs cursor-pointer ${
                  activeDesign?.id === d.id ? 'border-blue-600 bg-blue-50' : 'border-slate-200'
                }`}
              >
                <div className="flex items-center gap-2">
                  <input
                    type="checkbox"
                    checked={selectedIds.includes(d.id)}
                    onClick={(e) => e.stopPropagation()}
                    onChange={() =>
                      setSelectedIds((prev) =>
                        prev.includes(d.id) ? prev.filter((id) => id !== d.id) : [...prev, d.id]
                      )
                    }
                  />
                  <span className="font-semibold truncate">{d.partName}</span>
                </div>
                <div className="text-[11px] text-slate-500 pl-5">{d.partNumber} · {d.revision}</div>
              </div>
            ))}
          </div>
        </aside>

        {/* Active Design Editor (FR-REQ-03..06) */}
        <section className="lg:col-span-3 bg-white border border-slate-200 rounded-xl p-5 space-y-4">
          {activeDesign ? (
            <>
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3">
                <div>
                  <h2 className="font-bold text-base text-slate-900">{activeDesign.partName} ({activeDesign.revision})</h2>
                  <div className="text-xs text-slate-500">Part #: {activeDesign.partNumber}</div>
                </div>
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() =>
                      handleApplyShared(selectedIds.length > 0 ? selectedIds : undefined)
                    }
                    className="px-3 py-1.5 rounded border border-slate-300 text-xs font-medium"
                  >
                    Apply Shared to Selected
                  </button>
                  <button
                    type="button"
                    onClick={handleContinue}
                    className="px-5 py-1.5 rounded bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold"
                  >
                    Continue →
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 text-xs">
                <Select
                  label={`Material (${activeDesign.sourceMap?.material || 'CUSTOMER_ENTRY'})`}
                  value={activeDesign.material || 'ABS'}
                  options={MATERIALS}
                  onChange={(v) => handleUpdateActive({ material: v })}
                />
                {activeDesign.material === 'Custom' && (
                  <TextField
                    label="Specific Material Grade"
                    value={activeDesign.materialGrade || ''}
                    onBlur={(v) => handleUpdateActive({ materialGrade: v })}
                  />
                )}
                <Select
                  label="Colour"
                  value={activeDesign.colour || 'Black'}
                  options={COLOURS}
                  onChange={(v) => handleUpdateActive({ colour: v })}
                />
                {activeDesign.colour === 'Custom' && (
                  <TextField
                    label="PMS / Pantone Code"
                    value={activeDesign.pmsCode || ''}
                    onBlur={(v) => handleUpdateActive({ pmsCode: v })}
                  />
                )}
                <Select
                  label={`Finish (${activeDesign.sourceMap?.finish || 'CUSTOMER_ENTRY'})`}
                  value={activeDesign.finish || 'SPI-B2'}
                  options={FINISHES}
                  onChange={(v) => handleUpdateActive({ finish: v })}
                />
                {activeDesign.finish === 'Custom' && (
                  <TextField
                    label="Custom Finish Requirement"
                    value={activeDesign.customFinish || ''}
                    onBlur={(v) => handleUpdateActive({ customFinish: v })}
                  />
                )}
                <Select
                  label={`Tolerance (${activeDesign.sourceMap?.tolerance || 'CUSTOMER_ENTRY'})`}
                  value={activeDesign.tolerance || 'Standard'}
                  options={TOLERANCES}
                  onChange={(v) => handleUpdateActive({ tolerance: v })}
                />
                <Select
                  label={`Inspection (${activeDesign.sourceMap?.inspection || 'CUSTOMER_ENTRY'})`}
                  value={activeDesign.inspection || 'Dimensional to Drawing'}
                  options={INSPECTIONS}
                  onChange={(v) => handleUpdateActive({ inspection: v })}
                />
                <Select
                  label="Tool Life"
                  value={activeDesign.toolLife || '< 10k Parts'}
                  options={TOOL_LIVES}
                  onChange={(v) => handleUpdateActive({ toolLife: v })}
                />
                <Select
                  label="Lead Time"
                  value={activeDesign.leadTime || '3-4 weeks for T1'}
                  options={LEAD_TIMES}
                  onChange={(v) => handleUpdateActive({ leadTime: v })}
                />
                <label className="flex items-center gap-2 pt-5">
                  <input
                    type="checkbox"
                    checked={!!activeDesign.familyMoldAllowed}
                    onChange={(e) => handleUpdateActive({ familyMoldAllowed: e.target.checked })}
                  />
                  <span>Family Mold OK</span>
                </label>
              </div>
            </>
          ) : (
            <p className="text-sm text-slate-500">No designs found. Confirm CAD intake first.</p>
          )}
        </section>
      </div>
    </AppShell>
  );
};

function Select({ label, value, options, onChange }: { label: string; value: string; options: string[]; onChange: (v: string) => void }) {
  return (
    <div>
      <label className="block text-[11px] font-medium text-slate-600 mb-1">{label}</label>
      <select value={value} onChange={(e) => onChange(e.target.value)} className="w-full rounded border border-slate-300 px-2.5 py-1.5 bg-white">
        {options.map((o) => <option key={o} value={o}>{o}</option>)}
      </select>
    </div>
  );
}

function TextField({ label, value, onBlur }: { label: string; value: string; onBlur: (v: string) => void }) {
  const [val, setVal] = useState(value);
  return (
    <div>
      <label className="block text-[11px] font-medium text-slate-600 mb-1">{label}</label>
      <input value={val} onChange={(e) => setVal(e.target.value)} onBlur={() => onBlur(val)} className="w-full rounded border border-slate-300 px-2.5 py-1.5" />
    </div>
  );
}
