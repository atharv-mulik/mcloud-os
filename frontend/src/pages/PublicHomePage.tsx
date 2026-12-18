import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { PublicLayout } from '../components/PublicLayout';
import { useAuthStore } from '../stores/authStore';
import { ArrowRight, CheckCircle2, Shield, Cpu, Factory } from 'lucide-react';

export const PublicHomePage: React.FC = () => {
  const { user, setRememberedProcess } = useAuthStore();
  const navigate = useNavigate();

  const startQuote = (process = 'Injection Molding') => {
    setRememberedProcess(process);
    navigate(user ? '/customer/home' : '/login');
  };

  return (
    <PublicLayout>
      {/* Hero (FR-WEB-03) */}
      <section className="bg-gradient-to-br from-slate-900 via-slate-800 to-blue-950 text-white py-20 px-4 sm:px-6">
        <div className="max-w-7xl mx-auto grid grid-cols-1 lg:grid-cols-2 gap-12 items-center">
          <div>
            <span className="inline-block text-xs font-semibold uppercase tracking-wider px-3 py-1 rounded-full bg-blue-500/20 text-blue-300 border border-blue-400/30">
              MCLOUD Tooling + Production OS
            </span>
            <h1 className="mt-4 text-4xl sm:text-5xl font-bold tracking-tight leading-tight">
              From CAD Intake to Production Tooling, Guided in One OS.
            </h1>
            <p className="mt-4 text-slate-300 text-base sm:text-lg max-w-xl">
              Upload 3D CAD and 2D drawings, extract specifications automatically, validate DFM, and launch production tooling with full engineering oversight.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <button
                onClick={() => startQuote('Injection Molding')}
                className="inline-flex items-center gap-2 px-6 py-3 rounded-lg bg-blue-600 hover:bg-blue-500 font-semibold text-sm shadow-lg transition"
              >
                Get Quote Now <ArrowRight className="h-4 w-4" />
              </button>
              <Link
                to="/services"
                className="inline-flex items-center gap-2 px-6 py-3 rounded-lg bg-white/10 hover:bg-white/20 font-semibold text-sm border border-white/20 transition"
              >
                Explore Product Lines
              </Link>
            </div>
          </div>

          {/* MCLOUD Focus Card */}
          <div className="bg-white/10 backdrop-blur border border-white/15 rounded-2xl p-6 space-y-4">
            <div className="text-xs font-semibold uppercase tracking-wider text-blue-300">MCLOUD Focus</div>
            <h2 className="text-xl font-bold">Production-Grade Tooling &amp; Lifecycle Traceability</h2>
            <ul className="space-y-2.5 text-sm text-slate-200">
              <li className="flex items-start gap-2">
                <CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" />
                Automated CAD geometry bounding-box, drawing OCR &amp; AI spec extraction
              </li>
              <li className="flex items-start gap-2">
                <CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" />
                Deterministic eligibility scoring &amp; Solutions Engineering review
              </li>
              <li className="flex items-start gap-2">
                <CheckCircle2 className="h-4 w-4 text-emerald-400 mt-0.5 shrink-0" />
                Final DFM acceptance gate, supplier release, shipping &amp; reorders
              </li>
            </ul>
          </div>
        </div>
      </section>

      {/* Three Proof Cards */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 py-12 grid grid-cols-1 md:grid-cols-3 gap-6">
        <ProofCard
          icon={<Cpu className="h-5 w-5 text-blue-600" />}
          title="AI-Assisted Intake"
          desc="Extract material, finish, tolerance, and inspection callouts from drawings with source-tracked confidence."
        />
        <ProofCard
          icon={<Shield className="h-5 w-5 text-emerald-600" />}
          title="ITAR &amp; Quality Ready"
          desc="Controlled program handling, FAI, PPAP Level 3, CMM inspection, and immutable revision history."
        />
        <ProofCard
          icon={<Factory className="h-5 w-5 text-amber-600" />}
          title="Global Supplier Network"
          desc="Seamless handoff from Solutions Engineering quotes to PM supplier release and DDP landed cost."
        />
      </section>

      {/* Built For Row */}
      <section className="bg-slate-50 border-y border-slate-200 py-10 px-4 sm:px-6">
        <div className="max-w-7xl mx-auto">
          <div className="text-xs font-semibold uppercase tracking-wider text-slate-500 text-center">Built For</div>
          <div className="mt-4 grid grid-cols-2 md:grid-cols-4 gap-4 text-center">
            {['Engineering', 'Sourcing', 'Operations', 'Supply Chain'].map((team) => (
              <div key={team} className="bg-white border border-slate-200 rounded-lg py-4 px-3 font-semibold text-slate-800 text-sm">
                {team}
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Three Engagement Paths (FR-WEB-04: Guided featured, Advisory never default) */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 py-14">
        <h2 className="text-2xl font-bold text-slate-900 text-center">Three Engagement Paths</h2>
        <div className="mt-8 grid grid-cols-1 md:grid-cols-3 gap-6">
          <div className="border border-slate-200 rounded-xl p-6 bg-white">
            <div className="text-xs font-semibold text-slate-500 uppercase">Self-Service</div>
            <h3 className="text-lg font-bold mt-1">Instant Quote</h3>
            <p className="text-sm text-slate-600 mt-2">
              For simple parts meeting size, material, and lead-time rules. Immediate budgetary tooling range.
            </p>
          </div>
          <div className="border-2 border-blue-600 rounded-xl p-6 bg-blue-50/40 relative">
            <span className="absolute -top-3 left-6 px-2.5 py-0.5 rounded-full bg-blue-600 text-white text-[11px] font-semibold">
              Featured Path
            </span>
            <div className="text-xs font-semibold text-blue-700 uppercase">Recommended</div>
            <h3 className="text-lg font-bold mt-1">Guided Mode</h3>
            <p className="text-sm text-slate-700 mt-2">
              Full multi-design CAD + drawing intake, Solutions Engineering review, family molds, and Final DFM sign-off.
            </p>
          </div>
          <div className="border border-slate-200 rounded-xl p-6 bg-white">
            <div className="text-xs font-semibold text-slate-500 uppercase">ICP-Fit Accounts Only</div>
            <h3 className="text-lg font-bold mt-1">Advisory</h3>
            <p className="text-sm text-slate-600 mt-2">
              Dedicated program architecture and supplier transfer advisory for qualified enterprise accounts.
            </p>
          </div>
        </div>
      </section>

      {/* Four Featured Product-Line Groups + 4-Step Quote Motion */}
      <section className="bg-slate-900 text-white py-14 px-4 sm:px-6">
        <div className="max-w-7xl mx-auto">
          <h2 className="text-2xl font-bold text-center">Featured Product-Line Groups</h2>
          <div className="mt-6 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            {[
              { group: 'Molding Processes', process: 'Injection Molding', desc: 'Injection, Overmolding, Insert, Two-Shot, Compression & RIM' },
              { group: 'Forming Processes', process: 'Thermoforming', desc: 'Vacuum Forming, Thermoforming, Blow & Rotational Molding' },
              { group: 'Die Cast Tooling', process: 'Die Casting', desc: 'High-pressure aluminum & zinc die cast tooling & parts' },
              { group: 'Extrusions', process: 'Extrusions', desc: 'Custom profile tooling, cut-to-length & inline finishing' },
            ].map((item) => (
              <button
                key={item.group}
                onClick={() => startQuote(item.process)}
                className="text-left bg-slate-800 hover:bg-slate-700 border border-slate-700 rounded-xl p-5 transition"
              >
                <div className="font-bold text-base">{item.group}</div>
                <p className="text-xs text-slate-300 mt-1.5">{item.desc}</p>
                <div className="mt-3 text-xs text-blue-400 font-semibold">Start Quote →</div>
              </button>
            ))}
          </div>

          <div className="mt-12 grid grid-cols-2 md:grid-cols-4 gap-4 text-center text-xs">
            {['1. Upload CAD & Drawings', '2. Confirm Requirements', '3. Quote & Final DFM', '4. Order & Production'].map((step) => (
              <div key={step} className="bg-slate-800/60 border border-slate-700 rounded-lg p-3 font-medium text-slate-200">
                {step}
              </div>
            ))}
          </div>
        </div>
      </section>
    </PublicLayout>
  );
};

function ProofCard({ icon, title, desc }: { icon: React.ReactNode; title: string; desc: string }) {
  return (
    <div className="border border-slate-200 rounded-xl p-5 bg-white shadow-sm">
      <div className="flex items-center gap-2 font-bold text-slate-900">
        {icon}
        <span>{title}</span>
      </div>
      <p className="text-sm text-slate-600 mt-2">{desc}</p>
    </div>
  );
}
