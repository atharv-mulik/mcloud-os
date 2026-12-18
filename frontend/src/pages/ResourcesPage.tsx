import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { PublicLayout } from '../components/PublicLayout';
import { apiFetch, apiUrl } from '../lib/api';
import { Download } from 'lucide-react';

interface ResourceCard {
  slug: string;
  title: string;
  category: string;
  summary: string;
  downloadUrl: string;
}

export const ResourcesPage: React.FC = () => {
  const { data: resources = [], isLoading } = useQuery({
    queryKey: ['public-resources'],
    queryFn: () => apiFetch<ResourceCard[]>('/api/v1/public/resources'),
  });

  return (
    <PublicLayout>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 py-12">
        <h1 className="text-3xl font-bold text-slate-900">Resource Center</h1>
        <p className="text-slate-600 mt-2">Downloadable engineering guides and checklists.</p>
        {isLoading ? (
          <p className="mt-6 text-sm text-slate-500">Loading resources...</p>
        ) : (
          <div className="mt-8 grid grid-cols-1 md:grid-cols-3 gap-6">
            {resources.map((r) => (
              <div key={r.slug} className="border border-slate-200 rounded-xl p-6 bg-white shadow-sm flex flex-col justify-between">
                <div>
                  <span className="text-[11px] font-semibold uppercase tracking-wider text-blue-600">{r.category}</span>
                  <h2 className="text-lg font-bold text-slate-900 mt-1">{r.title}</h2>
                  <p className="text-sm text-slate-600 mt-2">{r.summary}</p>
                </div>
                <a
                  href={apiUrl(r.downloadUrl)}
                  className="mt-5 inline-flex items-center justify-center gap-2 rounded-md bg-slate-900 hover:bg-slate-800 text-white px-4 py-2 text-xs font-medium"
                >
                  <Download className="h-3.5 w-3.5" /> Download PDF Guide
                </a>
              </div>
            ))}
          </div>
        )}
      </div>
    </PublicLayout>
  );
};
