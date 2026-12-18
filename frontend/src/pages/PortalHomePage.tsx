import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { useAuthStore } from '../stores/authStore';
import { useProjectStore, ActiveProjectSummary } from '../stores/projectStore';
import { apiFetch, ApiError } from '../lib/api';

const PORTAL_PROCESSES = [
  'Injection Molding',
  'Compression Molding',
  'Reaction Injection Molding',
  'Rotational Molding',
  'Vacuum Forming',
  'Thermoforming',
  'Die Casting',
  'Extrusions',
];

const GUIDED_FIT_TOPICS: Record<string, string[]> = {
  'Injection Molding': [
    'Geometry: draft angles, uniform wall thickness, ribs & undercuts',
    'Resin selection & volumetric shrinkage allowance',
    'Tooling strategy: prototype-to-production & family mold feasibility',
    'Dimensional tolerances & cosmetic SPI surface finish',
    'Annual volume & validation (FAI / PPAP Level 3)',
    'Overmolding, insert molding & two-shot (2K/3K) requirements',
  ],
  'Die Casting': [
    'Alloy selection (Aluminum A380, Zinc, Magnesium)',
    'Die construction, thermal management & slide actions',
    'Post-cast CNC machining stock & datum surfaces',
    'Porosity control & X-ray / leak testing requirements',
    'Surface treatment (chromate, powder coat, anodize)',
    'PPAP-style dimensional & metallurgical validation',
  ],
  Extrusions: [
    'Profile die design & wall-thickness balance',
    'Cut-to-length tolerances & inline punching',
    'Straightness, twist & bow limits',
    'Resin/alloy grade & UV/weatherability additives',
    'Coil vs. rigid stick packaging requirements',
    'Secondary fabrication & assembly compatibility',
  ],
};

function getToolingAsset(process: string): string {
  if (
    ['Vacuum Forming', 'Thermoforming', 'Blow Molding', 'Rotational Molding', 'Compression Molding', 'Reaction Injection Molding'].includes(process)
  ) {
    return 'Forming Asset';
  }
  if (process === 'Die Casting') return 'Die';
  if (process === 'Extrusions') return 'Tool / Mold / Die';
  return 'Mold';
}

export const PortalHomePage: React.FC = () => {
  const { user, rememberedProcess, setRememberedProcess } = useAuthStore();
  const { activeProject, setActiveProject } = useProjectStore();
  const navigate = useNavigate();

  const [targetProcess, setTargetProcess] = useState(
    rememberedProcess || activeProject?.targetProcess || 'Injection Molding'
  );
  const [quotePath, setQuotePath] = useState<'INSTANT' | 'GUIDED' | 'ENGINEERING'>(
    activeProject?.engineeringHelpRequested
      ? 'ENGINEERING'
      : activeProject?.quotePath || 'GUIDED'
  );
  const [complexity, setComplexity] = useState(activeProject?.complexity || 'MEDIUM');
  const [endUse, setEndUse] = useState(activeProject?.endUseDescription || '');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (rememberedProcess) {
      setTargetProcess(rememberedProcess);
      setRememberedProcess(null);
    }
  }, [rememberedProcess, setRememberedProcess]);

  const inferredAsset = getToolingAsset(targetProcess);
  const fitTopics =
    GUIDED_FIT_TOPICS[targetProcess] || [
      `Process-specific tooling & ${inferredAsset.toLowerCase()} architecture`,
      'Material grade, shrinkage & thermal stability',
      'Wall thickness, draft & parting line strategy',
      'Critical dimensions & tolerance baseline',
      'Cosmetic surface finish & texture callouts',
      'Production volume, lead time & inspection plan',
    ];

  const handleContinue = async () => {
    setSaving(true);
    setError(null);
    try {
      let project: ActiveProjectSummary;
      if (activeProject) {
        project = await apiFetch<ActiveProjectSummary>(`/api/v1/projects/${activeProject.id}/basics`, {
          method: 'PATCH',
          body: JSON.stringify({
            targetProcess,
            quotePath,
            engineeringHelpRequested: quotePath === 'ENGINEERING',
            complexity,
            endUseDescription: endUse,
          }),
        });
      } else {
        project = await apiFetch<ActiveProjectSummary>('/api/v1/projects', {
          method: 'POST',
          body: JSON.stringify({
            targetProcess,
            quotePath,
            complexity,
            endUseDescription: endUse,
          }),
        });
      }
      setActiveProject(project);
      navigate('/customer/cad-upload');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to save project basics.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <AppShell
      moduleName="Customer PUP"
      locationLabel="Portal Home"
      rfqOrigin={activeProject?.rfqOrigin || 'CUSTOMER_DRIVEN'}
      routeLabel={quotePath === 'INSTANT' ? 'Instant Quote' : 'Guided RFQ'}
      statusLabel={activeProject ? activeProject.flowStage : 'Portal Intake'}
      purchasableStatus={activeProject?.purchasableStatus || 'Non-purchasable'}
    >
      {/* Brand Strip (FR-UI-06) */}
      <div className="mb-5 bg-slate-900 text-white rounded-xl px-5 py-3 flex flex-wrap items-center justify-between gap-3 text-xs">
        <div className="flex items-center gap-3">
          <span className="font-bold text-sm text-blue-400">MCLOUD</span>
          <span className="text-slate-300">Processes · Get a Quote · MCLOUD Website</span>
        </div>
        <span className="text-slate-400">
          {activeProject ? `Active Project: ${activeProject.projectCode}` : 'New Program Intake'}
        </span>
      </div>

      {error && (
        <div className="mb-4 rounded-lg bg-red-50 border border-red-200 text-red-700 px-4 py-3 text-sm">
          {error}
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Program Basics Card (FR-CPH-01) */}
        <section className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-3">
          <h2 className="font-bold text-slate-900 text-base">Program Basics</h2>
          <div className="grid grid-cols-2 gap-3 text-xs">
            <div>
              <div className="text-slate-500">Customer / Company</div>
              <div className="font-semibold text-slate-900">{user?.companyName}</div>
            </div>
            <div>
              <div className="text-slate-500">Contact</div>
              <div className="font-semibold text-slate-900">{user?.fullName}</div>
            </div>
            <div>
              <div className="text-slate-500">Email</div>
              <div className="font-medium text-slate-800 truncate">{user?.email}</div>
            </div>
            <div>
              <div className="text-slate-500">Source (Read-only)</div>
              <div className="font-medium text-emerald-700">Front-facing Customer PUP</div>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700">End-Use Description of Parts</label>
            <textarea
              rows={4}
              value={endUse}
              onChange={(e) => setEndUse(e.target.value)}
              placeholder="Describe how the part is used, operating environment, and assembly context (used for DFM and Zonos DDP confidence)..."
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-xs focus:ring-2 focus:ring-blue-500 focus:outline-none"
            />
          </div>
        </section>

        {/* Technology Selector + Quote Path + Complexity (FR-CPH-02..05) */}
        <section className="lg:col-span-2 bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-5">
          <div>
            <div className="flex items-center justify-between">
              <h2 className="font-bold text-slate-900 text-base">1. Select Target Manufacturing Process</h2>
              <span className="text-xs px-2.5 py-1 rounded bg-blue-50 text-blue-700 font-medium">
                Tooling Asset: {inferredAsset}
              </span>
            </div>
            <div className="mt-3 grid grid-cols-2 sm:grid-cols-4 gap-2.5">
              {PORTAL_PROCESSES.map((proc) => (
                <button
                  key={proc}
                  type="button"
                  onClick={() => setTargetProcess(proc)}
                  className={`text-left px-3 py-2.5 rounded-lg border text-xs font-medium transition ${
                    targetProcess === proc
                      ? 'border-blue-600 bg-blue-50 text-blue-800'
                      : 'border-slate-200 hover:border-slate-300 text-slate-700'
                  }`}
                >
                  {proc}
                </button>
              ))}
            </div>
          </div>

          <div>
            <h2 className="font-bold text-slate-900 text-base">2. Choose How to Start</h2>
            <div className="mt-2.5 grid grid-cols-1 sm:grid-cols-3 gap-3">
              {[
                { id: 'INSTANT', title: 'Instant Quote', desc: 'Simple parts passing eligibility rules' },
                { id: 'GUIDED', title: 'Guided RFQ', desc: 'Multi-design tooling & SE review' },
                { id: 'ENGINEERING', title: 'Talk to Engineering', desc: 'Design & process guidance first' },
              ].map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => setQuotePath(opt.id as 'INSTANT' | 'GUIDED' | 'ENGINEERING')}
                  className={`text-left p-3 rounded-lg border transition ${
                    quotePath === opt.id
                      ? 'border-blue-600 bg-blue-50'
                      : 'border-slate-200 hover:border-slate-300'
                  }`}
                >
                  <div className="font-semibold text-xs text-slate-900">{opt.title}</div>
                  <div className="text-[11px] text-slate-600 mt-0.5">{opt.desc}</div>
                </button>
              ))}
            </div>
          </div>

          <div className="bg-slate-50 border border-slate-200 rounded-lg p-4">
            <div className="text-xs font-semibold text-slate-800">
              Fit Criteria — {targetProcess} ({quotePath === 'INSTANT' ? 'Instant Quote' : 'Guided RFQ'})
            </div>
            <ul className="mt-2 grid grid-cols-1 sm:grid-cols-2 gap-1.5 text-xs text-slate-600 list-disc pl-4">
              {fitTopics.map((topic) => (
                <li key={topic}>{topic}</li>
              ))}
            </ul>
          </div>

          <div>
            <h2 className="font-bold text-slate-900 text-base">3. Self-Rate Part Complexity</h2>
            <div className="mt-2.5 grid grid-cols-1 sm:grid-cols-3 gap-3">
              {[
                { id: 'SIMPLE', label: 'Simple geometry' },
                { id: 'MEDIUM', label: 'Some side actions or added requirements' },
                { id: 'COMPLEX', label: 'Complex geometry or advanced requirements' },
              ].map((c) => (
                <button
                  key={c.id}
                  type="button"
                  onClick={() => setComplexity(c.id)}
                  className={`text-left px-3 py-2.5 rounded-lg border text-xs font-medium ${
                    complexity === c.id
                      ? 'border-blue-600 bg-blue-50 text-blue-800'
                      : 'border-slate-200 text-slate-700'
                  }`}
                >
                  {c.label}
                </button>
              ))}
            </div>
          </div>

          <div className="flex justify-end pt-2">
            <button
              type="button"
              disabled={saving}
              onClick={handleContinue}
              className="px-6 py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white text-sm font-semibold shadow-sm transition"
            >
              {saving ? 'Saving Program...' : 'Continue to CAD Upload →'}
            </button>
          </div>
        </section>
      </div>
    </AppShell>
  );
};
