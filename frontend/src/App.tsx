import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { LoginPage } from './pages/LoginPage';
import { RegisterPage } from './pages/RegisterPage';
import { PublicHomePage } from './pages/PublicHomePage';
import { ServicesPage } from './pages/ServicesPage';
import { IndustriesPage } from './pages/IndustriesPage';
import { ResourcesPage } from './pages/ResourcesPage';
import { ContactPage } from './pages/ContactPage';
import { OrgChartPage } from './pages/OrgChartPage';
import { PortalHomePage } from './pages/PortalHomePage';
import { CadUploadPage } from './pages/CadUploadPage';
import { CadIntakeConfirmPage } from './pages/CadIntakeConfirmPage';
import { RequirementsPage } from './pages/RequirementsPage';
import { EligibilityPage } from './pages/EligibilityPage';
import { InstantQuotePage } from './pages/InstantQuotePage';
import { RfqSummaryPage } from './pages/RfqSummaryPage';
import { CustomerProjectsPage } from './pages/CustomerProjectsPage';
import { CrmHandoffPage } from './pages/CrmHandoffPage';
import { SalesRfqQueuePage } from './pages/SalesRfqQueuePage';
import { QuoteBuilderPage } from './pages/QuoteBuilderPage';
import { HandoffMappingPage } from './pages/HandoffMappingPage';
import { ZonosDdpPage } from './pages/ZonosDdpPage';
import { GuidedWorkspacePage, TalkToEngineerPage } from './pages/GuidedWorkspacePage';
import { DfmLitePage } from './pages/DfmLitePage';
import { StakeholdersPage } from './pages/StakeholdersPage';
import { FinalDfmPage } from './pages/FinalDfmPage';
import { PlaceOrderPage, OrderReceiptPage } from './pages/PlaceOrderPage';
import { SalesOrderProcessingPage } from './pages/SalesOrderProcessingPage';
import { PmWorkspacePage } from './pages/PmWorkspacePage';
import { CrmPage } from './pages/CrmPage';
import { AppShell } from './components/AppShell';
import { useAuthStore, Role } from './stores/authStore';

const queryClient = new QueryClient();

const ProtectedRoute: React.FC<{ allowedRoles?: Role[]; children: React.ReactNode }> = ({
  allowedRoles,
  children,
}) => {
  const { user } = useAuthStore();
  if (!user) return <Navigate to="/login" replace />;
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to="/" replace />;
  }
  return <>{children}</>;
};

const PlaceholderScreen: React.FC<{ moduleName: string; locationLabel: string; note?: string }> = ({
  moduleName,
  locationLabel,
  note = 'Implemented in the next development phase.',
}) => (
  <AppShell moduleName={moduleName} locationLabel={locationLabel}>
    <div className="bg-white border border-slate-200 rounded-xl p-6">
      <h1 className="text-lg font-bold text-slate-900">{moduleName} — {locationLabel}</h1>
      <p className="text-sm text-slate-600 mt-1">{note}</p>
    </div>
  </AppShell>
);

export const App: React.FC = () => (
  <QueryClientProvider client={queryClient}>
    <BrowserRouter>
      <Routes>
        {/* MCLOUD Public Website */}
        <Route path="/" element={<PublicHomePage />} />
        <Route path="/services" element={<ServicesPage />} />
        <Route path="/industries" element={<IndustriesPage />} />
        <Route path="/resources" element={<ResourcesPage />} />
        <Route path="/contact" element={<ContactPage />} />
        <Route path="/org-chart" element={<OrgChartPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />

        {/* Customer PUP */}
        <Route
          path="/customer/home"
          element={
            <ProtectedRoute>
              <PortalHomePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/cad-upload"
          element={
            <ProtectedRoute>
              <CadUploadPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/cad-confirm"
          element={
            <ProtectedRoute>
              <CadIntakeConfirmPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/requirements"
          element={
            <ProtectedRoute>
              <RequirementsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/eligibility"
          element={
            <ProtectedRoute>
              <EligibilityPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/instant-quote"
          element={
            <ProtectedRoute>
              <InstantQuotePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/rfq-summary"
          element={
            <ProtectedRoute>
              <RfqSummaryPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/crm-handoff"
          element={
            <ProtectedRoute>
              <CrmHandoffPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/projects"
          element={
            <ProtectedRoute>
              <CustomerProjectsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/dfm-lite"
          element={
            <ProtectedRoute>
              <DfmLitePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/stakeholders"
          element={
            <ProtectedRoute>
              <StakeholdersPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/final-dfm"
          element={
            <ProtectedRoute>
              <FinalDfmPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/place-order"
          element={
            <ProtectedRoute>
              <PlaceOrderPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/customer/order-receipt"
          element={
            <ProtectedRoute>
              <OrderReceiptPage />
            </ProtectedRoute>
          }
        />

        {/* Sales PUP */}
        <Route
          path="/sales/rfq-queue"
          element={
            <ProtectedRoute allowedRoles={['SALES_ENGINEER', 'ADMIN']}>
              <SalesRfqQueuePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/sales/guided-workspace"
          element={
            <ProtectedRoute allowedRoles={['SALES_ENGINEER', 'ADMIN']}>
              <GuidedWorkspacePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/sales/talk-to-engineer"
          element={
            <ProtectedRoute allowedRoles={['SALES_ENGINEER', 'ADMIN']}>
              <TalkToEngineerPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/sales/handoff-mapping"
          element={
            <ProtectedRoute allowedRoles={['SALES_ENGINEER', 'ADMIN']}>
              <HandoffMappingPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/sales/quote-builder"
          element={
            <ProtectedRoute allowedRoles={['SALES_ENGINEER', 'ADMIN']}>
              <QuoteBuilderPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/sales/zonos-ddp"
          element={
            <ProtectedRoute allowedRoles={['SALES_ENGINEER', 'ADMIN']}>
              <ZonosDdpPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/sales/order-processing"
          element={
            <ProtectedRoute allowedRoles={['SALES_ENGINEER', 'ADMIN']}>
              <SalesOrderProcessingPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/pm/project-management"
          element={
            <ProtectedRoute allowedRoles={['PROJECT_MANAGER', 'ADMIN']}>
              <PmWorkspacePage section="release" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/pm/shipping"
          element={
            <ProtectedRoute allowedRoles={['PROJECT_MANAGER', 'ADMIN']}>
              <PmWorkspacePage section="shipping" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/pm/quality"
          element={
            <ProtectedRoute allowedRoles={['PROJECT_MANAGER', 'ADMIN']}>
              <PmWorkspacePage section="quality" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/pm/issues"
          element={
            <ProtectedRoute allowedRoles={['PROJECT_MANAGER', 'ADMIN']}>
              <PmWorkspacePage section="issues" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/pm/comms"
          element={
            <ProtectedRoute allowedRoles={['PROJECT_MANAGER', 'ADMIN']}>
              <PmWorkspacePage section="comms" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/crm"
          element={
            <ProtectedRoute allowedRoles={['SALES_ENGINEER', 'PROJECT_MANAGER', 'CRM_USER', 'ADMIN']}>
              <CrmPage />
            </ProtectedRoute>
          }
        />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  </QueryClientProvider>
);

export default App;
