import { create } from 'zustand';

export interface ActiveProjectSummary {
  id: string;
  projectCode: string;
  accountId: string;
  companyName: string;
  contactName: string;
  contactEmail: string;
  contactPhone: string;
  rfqOrigin: 'CUSTOMER_DRIVEN' | 'SALES_DRIVEN' | 'SALES_DRIVEN_REORDER';
  rfqOriginSource: string;
  targetProcess: string;
  inferredToolingAsset: string;
  quotePath: 'INSTANT' | 'GUIDED';
  engineeringHelpRequested: boolean;
  complexity: string;
  endUseDescription: string | null;
  flowStage: string;
  purchasableStatus: string;
}

interface ProjectState {
  activeProject: ActiveProjectSummary | null;
  setActiveProject: (project: ActiveProjectSummary | null) => void;
}

export const useProjectStore = create<ProjectState>((set) => ({
  activeProject: null,
  setActiveProject: (project) => set({ activeProject: project }),
}));
