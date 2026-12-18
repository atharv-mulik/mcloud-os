import { create } from 'zustand';

export type Role =
  | 'CUSTOMER_EDITOR'
  | 'CUSTOMER_APPROVER'
  | 'SALES_ENGINEER'
  | 'PROJECT_MANAGER'
  | 'CRM_USER'
  | 'ADMIN';

export interface UserProfile {
  userId: string;
  accountId: string | null;
  contactId: string | null;
  email: string;
  fullName: string;
  companyName: string;
  role: Role;
  emailVerified: boolean;
}

interface AuthState {
  token: string | null;
  user: UserProfile | null;
  rememberedProcess: string | null;
  setAuth: (token: string, user: UserProfile) => void;
  setRememberedProcess: (process: string | null) => void;
  logout: () => void;
}

const STORAGE_KEY = 'mcloud_auth_v1';

function loadInitial(): { token: string | null; user: UserProfile | null } {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY);
    if (!raw) return { token: null, user: null };
    return JSON.parse(raw);
  } catch {
    return { token: null, user: null };
  }
}

const initial = loadInitial();

export const useAuthStore = create<AuthState>((set) => ({
  token: initial.token,
  user: initial.user,
  rememberedProcess: null,
  setAuth: (token, user) => {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ token, user }));
    set({ token, user });
  },
  setRememberedProcess: (process) => set({ rememberedProcess: process }),
  logout: () => {
    sessionStorage.removeItem(STORAGE_KEY);
    set({ token: null, user: null, rememberedProcess: null });
  },
}));
