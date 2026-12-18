import React from 'react';
import { PublicLayout } from '../components/PublicLayout';

const TEAMS = [
  { role: 'Solutions Engineering', scope: 'DFM review, tooling optimization, quote engineering & overrides' },
  { role: 'Sales & Account Management', scope: 'Customer RFQ intake, Quote Builder, Zonos DDP & order activation' },
  { role: 'Project Management (PM PUP)', scope: 'Supplier release, Work Orders, Packing Slips, shipping & quality' },
  { role: 'Operations & Quality', scope: 'FAI, PPAP Level 3, CMM inspection & issue resolution' },
];

export const OrgChartPage: React.FC = () => (
  <PublicLayout>
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-12">
      <h1 className="text-3xl font-bold text-slate-900">MCLOUD &amp; PrintForm Organization</h1>
      <p className="text-slate-600 mt-2">Cross-functional teams supporting your tooling and production program.</p>
      <div className="mt-8 grid grid-cols-1 md:grid-cols-2 gap-6">
        {TEAMS.map((t) => (
          <div key={t.role} className="border border-slate-200 rounded-xl p-6 bg-white shadow-sm">
            <h2 className="text-lg font-bold text-slate-900">{t.role}</h2>
            <p className="text-sm text-slate-600 mt-2">{t.scope}</p>
          </div>
        ))}
      </div>
    </div>
  </PublicLayout>
);
