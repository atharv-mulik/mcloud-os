import React from 'react';
import { PublicLayout } from '../components/PublicLayout';

const INDUSTRIES = [
  { name: 'Medical', desc: 'ISO-compliant housings, fluidics, and cleanroom-ready production tooling.' },
  { name: 'Industrial', desc: 'Rugged enclosures, gears, and high-durability structural components.' },
  { name: 'Robotics', desc: 'Lightweight precision brackets, end-effectors, and sensor mounts.' },
  { name: 'Consumer Products', desc: 'High-cosmetic SPI-A/B finishes, textured enclosures, and retail packaging.' },
  { name: 'Mobility', desc: 'Automotive & EV under-hood polymers, die-cast housings, and connectors.' },
  { name: 'Energy & Infrastructure', desc: 'Weather-resistant, UV-stabilized, and flame-retardant field components.' },
];

export const IndustriesPage: React.FC = () => (
  <PublicLayout>
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-12">
      <h1 className="text-3xl font-bold text-slate-900">Industries Served</h1>
      <div className="mt-8 grid grid-cols-1 md:grid-cols-3 gap-6">
        {INDUSTRIES.map((ind) => (
          <div key={ind.name} className="border border-slate-200 rounded-xl p-6 bg-white shadow-sm">
            <h2 className="text-lg font-bold text-slate-900">{ind.name}</h2>
            <p className="text-sm text-slate-600 mt-2">{ind.desc}</p>
          </div>
        ))}
      </div>
    </div>
  </PublicLayout>
);
