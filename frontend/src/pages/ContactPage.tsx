import React, { useState } from 'react';
import { PublicLayout } from '../components/PublicLayout';
import { apiFetch, ApiError } from '../lib/api';

const PROGRAM_TYPES = [
  'Tooling / mold quote',
  'Supplier transfer',
  'Guided launch partner request',
  'Advisory / ICP-fit discussion',
  'Process selection help',
  'General question',
];

export const ContactPage: React.FC = () => {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [programType, setProgramType] = useState(PROGRAM_TYPES[0]);
  const [message, setMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [resultId, setResultId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    setResultId(null);
    try {
      const res = await apiFetch<{ quoteId: string }>('/api/v1/public/contact', {
        method: 'POST',
        body: JSON.stringify({ name, email, programType, message }),
      });
      setResultId(res.quoteId);
      setName('');
      setEmail('');
      setMessage('');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to submit inquiry.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <PublicLayout>
      <div className="max-w-2xl mx-auto px-4 sm:px-6 py-12">
        <h1 className="text-3xl font-bold text-slate-900">Contact / Request a Quote</h1>
        <p className="text-slate-600 mt-2">Submit your program inquiry directly into our engineering CRM queue.</p>

        {resultId && (
          <div className="mt-4 rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800 px-4 py-3 text-sm">
            Inquiry received! Reference ID: <strong>{resultId}</strong>. Our Solutions Engineering team will follow up shortly.
          </div>
        )}
        {error && (
          <div className="mt-4 rounded-lg bg-red-50 border border-red-200 text-red-700 px-4 py-3 text-sm">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="mt-6 space-y-4 bg-white border border-slate-200 rounded-xl p-6 shadow-sm">
          <div>
            <label className="block text-xs font-medium text-slate-700">Name *</label>
            <input required value={name} onChange={(e) => setName(e.target.value)} className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Work Email *</label>
            <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Program Type *</label>
            <select value={programType} onChange={(e) => setProgramType(e.target.value)} className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm bg-white">
              {PROGRAM_TYPES.map((pt) => <option key={pt} value={pt}>{pt}</option>)}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Message *</label>
            <textarea required rows={4} value={message} onChange={(e) => setMessage(e.target.value)} className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-md bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white py-2.5 text-sm font-medium"
          >
            {submitting ? 'Submitting...' : 'Submit Inquiry'}
          </button>
        </form>
      </div>
    </PublicLayout>
  );
};
