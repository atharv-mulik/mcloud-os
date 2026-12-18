import React from 'react';
import { useNavigate } from 'react-router-dom';
import { PublicLayout } from '../components/PublicLayout';
import { useAuthStore } from '../stores/authStore';

const PRODUCT_LINE_CARDS = [
  { name: 'Injection Molding', process: 'Injection Molding', group: 'Molding', desc: 'Single-cavity, multi-cavity, and family production molds.' },
  { name: 'Overmolding & Insert Molding', process: 'Injection Molding', group: 'Molding', desc: '2K/3K and metal/threaded insert molding.' },
  { name: 'Compression & RIM', process: 'Compression Molding', group: 'Molding', desc: 'Thermoset compression and reaction injection molding.' },
  { name: 'Vacuum & Thermoforming', process: 'Thermoforming', group: 'Forming', desc: 'Heavy-gauge and thin-gauge forming assets.' },
  { name: 'Blow & Rotational Molding', process: 'Rotational Molding', group: 'Forming', desc: 'Hollow structural parts and tanks.' },
  { name: 'Die Cast Tooling & Parts', process: 'Die Casting', group: 'Die Cast', desc: 'Aluminum, magnesium, and zinc die casting.' },
  { name: 'Extrusions', process: 'Extrusions', group: 'Extrusions', desc: 'Custom plastic and aluminum profile dies.' },
];

export const ServicesPage: React.FC = () => {
  const { user, setRememberedProcess } = useAuthStore();
  const navigate = useNavigate();

  const handleSelect = (process: string) => {
    setRememberedProcess(process);
    navigate(user ? '/customer/home' : '/login');
  };

  return (
    <PublicLayout>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 py-12">
        <h1 className="text-3xl font-bold text-slate-900">Manufacturing Services &amp; Product Lines</h1>
        <p className="text-slate-600 mt-2">Select any product line to start a quote with that process pre-selected.</p>

        <div className="mt-8 grid grid-cols-1 md:grid-cols-3 gap-6">
          {PRODUCT_LINE_CARDS.map((card) => (
            <button
              key={card.name}
              onClick={() => handleSelect(card.process)}
              className="text-left border border-slate-200 hover:border-blue-500 rounded-xl p-6 bg-white shadow-sm hover:shadow transition"
            >
              <span className="text-[11px] font-semibold uppercase tracking-wider text-blue-600">{card.group}</span>
              <h2 className="text-lg font-bold text-slate-900 mt-1">{card.name}</h2>
              <p className="text-sm text-slate-600 mt-2">{card.desc}</p>
              <div className="mt-4 text-xs font-semibold text-blue-600">Get Quote ({card.process}) →</div>
            </button>
          ))}
        </div>
      </div>
    </PublicLayout>
  );
};
