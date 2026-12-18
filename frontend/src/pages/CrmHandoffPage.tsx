import React from 'react';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';

export const CrmHandoffPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  return (
    <AppShell moduleName="Customer PUP" locationLabel="CRM Handoff" rfqOrigin={activeProject?.rfqOrigin || 'CUSTOMER_DRIVEN'}>
      <div className="max-w-xl bg-white border border-slate-200 rounded-xl p-6 shadow-sm space-y-3 text-xs">
        <h1 className="text-lg font-bold text-slate-900">CRM Handoff Summary</h1>
        <div>Route: <strong>Sales</strong></div>
        <div>Customer: <strong>{activeProject?.companyName || '—'}</strong></div>
        <div>Process: <strong>{activeProject?.targetProcess || '—'}</strong></div>
        <div>RFQ Source: <strong>{activeProject?.rfqOriginSource || 'Front-facing Customer PUP'}</strong></div>
        <div>Next Action Date: <strong>{new Date().toISOString().slice(0, 10)}</strong></div>
      </div>
    </AppShell>
  );
};
