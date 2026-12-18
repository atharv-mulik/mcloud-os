import React from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuthStore } from '../stores/authStore';
import { Building2, LogOut, ShieldCheck, Layers } from 'lucide-react';

interface AppShellProps {
  moduleName: string;
  locationLabel: string;
  rfqOrigin?: 'CUSTOMER_DRIVEN' | 'SALES_DRIVEN' | 'SALES_DRIVEN_REORDER' | null;
  routeLabel?: string;
  statusLabel?: string;
  purchasableStatus?: string;
  revisionLabel?: string;
  children: React.ReactNode;
}

export const AppShell: React.FC<AppShellProps> = ({
  moduleName,
  locationLabel,
  rfqOrigin = null,
  routeLabel = 'Supply Chain Partner',
  statusLabel,
  purchasableStatus = 'Non-purchasable',
  revisionLabel = 'Rev 1 Editable',
  children,
}) => {
  const { user, logout } = useAuthStore();
  const navigate = useNavigate();
  const location = useLocation();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const isInternal = user && ['SALES_ENGINEER', 'PROJECT_MANAGER', 'CRM_USER', 'ADMIN'].includes(user.role);
  const isCustomer = user && ['CUSTOMER_EDITOR', 'CUSTOMER_APPROVER'].includes(user.role);

  const originBadge =
    rfqOrigin === 'CUSTOMER_DRIVEN'
      ? 'bg-emerald-100 text-emerald-800 border-emerald-300'
      : rfqOrigin
        ? 'bg-amber-100 text-amber-800 border-amber-300'
        : 'bg-slate-100 text-slate-700 border-slate-200';

  return (
    <div className="min-h-screen flex bg-slate-50">
      {/* Role-filtered Sidebar (FR-UI-01) */}
      <aside className="w-64 bg-slate-900 text-slate-100 flex flex-col shrink-0">
        <div className="p-4 border-b border-slate-800 flex items-center gap-2">
          <Layers className="h-6 w-6 text-blue-400" />
          <div>
            <div className="font-bold tracking-tight text-sm">MCLOUD OS</div>
            <div className="text-[11px] text-slate-400">Tooling + Production</div>
          </div>
        </div>

        <nav className="flex-1 p-3 space-y-4 text-sm overflow-y-auto">
          <div>
            <div className="px-2 pb-1 text-[11px] uppercase tracking-wider text-slate-400">Public</div>
            <SidebarLink to="/" label="MCLOUD Website" active={location.pathname === '/'} />
          </div>

          {(isCustomer || isInternal) && (
            <div>
              <div className="px-2 pb-1 text-[11px] uppercase tracking-wider text-slate-400">Customer PUP</div>
              <SidebarLink to="/customer/home" label="Portal Home" active={location.pathname === '/customer/home'} />
              <SidebarLink to="/customer/dfm-lite" label="DFM Lite" active={location.pathname === '/customer/dfm-lite'} />
              <SidebarLink to="/customer/stakeholders" label="Stakeholders" active={location.pathname === '/customer/stakeholders'} />
              <SidebarLink to="/customer/final-dfm" label="Final DFM Review" active={location.pathname === '/customer/final-dfm'} />
              <SidebarLink to="/customer/place-order" label="Place Order" active={location.pathname === '/customer/place-order'} />
              <SidebarLink to="/customer/projects" label="Quotes / Projects" active={location.pathname === '/customer/projects'} />
            </div>
          )}

          {user && (user.role === 'SALES_ENGINEER' || user.role === 'ADMIN') && (
            <div>
              <div className="px-2 pb-1 text-[11px] uppercase tracking-wider text-slate-400">Sales PUP</div>
              <SidebarLink to="/sales/rfq-queue" label="RFQ Intake Queue" active={location.pathname === '/sales/rfq-queue'} />
              <SidebarLink to="/sales/guided-workspace" label="Guided Workspace" active={location.pathname === '/sales/guided-workspace'} />
              <SidebarLink to="/sales/handoff-mapping" label="Handoff Mapping" active={location.pathname === '/sales/handoff-mapping'} />
              <SidebarLink to="/sales/quote-builder" label="Quote Builder" active={location.pathname === '/sales/quote-builder'} />
              <SidebarLink to="/sales/zonos-ddp" label="Zonos DDP" active={location.pathname === '/sales/zonos-ddp'} />
              <SidebarLink to="/sales/order-processing" label="Order Processing" active={location.pathname === '/sales/order-processing'} />
            </div>
          )}

          {user && (user.role === 'PROJECT_MANAGER' || user.role === 'ADMIN') && (
            <div>
              <div className="px-2 pb-1 text-[11px] uppercase tracking-wider text-slate-400">PM PUP</div>
              <SidebarLink to="/pm/project-management" label="Project Management" active={location.pathname === '/pm/project-management'} />
              <SidebarLink to="/pm/shipping" label="Shipping & Tracking" active={location.pathname === '/pm/shipping'} />
              <SidebarLink to="/pm/quality" label="Quality" active={location.pathname === '/pm/quality'} />
              <SidebarLink to="/pm/issues" label="Issue Resolution" active={location.pathname === '/pm/issues'} />
              <SidebarLink to="/pm/comms" label="Comms & Contacts" active={location.pathname === '/pm/comms'} />
            </div>
          )}

          {isInternal && (
            <div>
              <div className="px-2 pb-1 text-[11px] uppercase tracking-wider text-slate-400">CRM</div>
              <SidebarLink to="/crm" label="CRM Workspace" active={location.pathname.startsWith('/crm')} />
            </div>
          )}
        </nav>

        <div className="p-3 border-t border-slate-800 text-xs">
          {user ? (
            <div className="space-y-2">
              <div className="flex items-center gap-2 text-slate-200 font-medium truncate">
                <ShieldCheck className="h-4 w-4 text-emerald-400 shrink-0" />
                <span className="truncate">{user.fullName}</span>
              </div>
              <div className="flex items-center gap-2 text-slate-400 truncate">
                <Building2 className="h-3.5 w-3.5 shrink-0" />
                <span className="truncate">{user.companyName}</span>
              </div>
              <div className="text-[11px] text-blue-300">{user.role}</div>
              <button
                onClick={handleLogout}
                className="w-full mt-1 flex items-center justify-center gap-1.5 rounded bg-slate-800 hover:bg-slate-700 py-1.5 text-slate-200 transition"
              >
                <LogOut className="h-3.5 w-3.5" /> Sign Out
              </button>
            </div>
          ) : (
            <div className="space-y-1.5">
              <Link to="/login" className="block w-full text-center rounded bg-blue-600 hover:bg-blue-500 py-1.5 font-medium">
                Sign In
              </Link>
              <Link to="/register" className="block w-full text-center rounded bg-slate-800 hover:bg-slate-700 py-1.5">
                Register Now
              </Link>
            </div>
          )}
        </div>
      </aside>

      {/* Main Content + Status Bar (FR-UI-04) */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="bg-white border-b border-slate-200 px-5 py-2.5 flex flex-wrap items-center gap-2 text-xs">
          <span className="font-semibold text-slate-800">Module: {moduleName}</span>
          <span className="text-slate-300">|</span>
          {rfqOrigin && (
            <>
              <span className={`px-2 py-0.5 rounded border font-medium ${originBadge}`}>
                {rfqOrigin.replace(/_/g, ' ')}
              </span>
              <span className="text-slate-300">|</span>
            </>
          )}
          <span className="text-slate-600">Location: <strong>{locationLabel}</strong></span>
          <span className="text-slate-300">|</span>
          <span className="text-slate-600">Route: <strong>{routeLabel}</strong></span>
          <span className="text-slate-300">|</span>
          <span className="text-slate-600">
            Status: <strong>{statusLabel || (user ? 'Signed In' : 'Sign In Required')}</strong>
          </span>
          <span className="text-slate-300">|</span>
          <span className="text-slate-600">{purchasableStatus}</span>
          <span className="text-slate-300">|</span>
          <span className="text-slate-500">{revisionLabel}</span>
        </header>

        <main className="flex-1 p-6">{children}</main>
      </div>
    </div>
  );
};

function SidebarLink({ to, label, active }: { to: string; label: string; active: boolean }) {
  return (
    <Link
      to={to}
      className={`block px-2.5 py-1.5 rounded transition ${
        active ? 'bg-blue-600 text-white font-medium' : 'text-slate-300 hover:bg-slate-800 hover:text-white'
      }`}
    >
      {label}
    </Link>
  );
}
