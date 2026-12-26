import { lazy, Suspense, type ReactNode } from "react"
import { Navigate, Route, Routes } from "react-router"
import { PLATFORM_ROLES, PROVIDER_ROLES } from "@/auth/roles"
import { AppLayout } from "@/layouts/AppLayout"
import { DashboardPage } from "@/pages/DashboardPage"
import { LoginPage } from "@/pages/LoginPage"
import { NotFoundPage } from "@/pages/NotFoundPage"
import { ProfilePage } from "@/pages/ProfilePage"
import { RegisterPage } from "@/pages/RegisterPage"
import { NAVIGATION } from "@/routes/navigation"
import { ProtectedRoute, RequireRole } from "@/routes/ProtectedRoute"

// lazy: the browser loads the code of these pages only when somebody opens them
const BillsPage = lazy(() => import("@/pages/BillsPage"))
const CallCentresPage = lazy(() => import("@/pages/CallCentresPage"))
const CompareProvidersPage = lazy(() => import("@/pages/CompareProvidersPage"))
const CrmCustomersPage = lazy(() => import("@/pages/CrmCustomersPage"))
const CustomerBillsPage = lazy(() => import("@/pages/CustomerBillsPage"))
const CustomerComplaintsPage = lazy(() => import("@/pages/CustomerComplaintsPage"))
const CustomerMetersPage = lazy(() => import("@/pages/CustomerMetersPage"))
const InstallationsPage = lazy(() => import("@/pages/InstallationsPage"))
const InvitationsPage = lazy(() => import("@/pages/InvitationsPage"))
const InvoicesPage = lazy(() => import("@/pages/InvoicesPage"))
const LocationsPage = lazy(() => import("@/pages/LocationsPage"))
const MeterTypesPage = lazy(() => import("@/pages/MeterTypesPage"))
const MetersPage = lazy(() => import("@/pages/MetersPage"))
const MyComplaintsPage = lazy(() => import("@/pages/MyComplaintsPage"))
const MyInstallationsPage = lazy(() => import("@/pages/MyInstallationsPage"))
const PlatformStaffPage = lazy(() => import("@/pages/PlatformStaffPage"))
const PortfoliosPage = lazy(() => import("@/pages/PortfoliosPage"))
const ProvidersPage = lazy(() => import("@/pages/ProvidersPage"))
const ServiceAreasPage = lazy(() => import("@/pages/ServiceAreasPage"))
const TenantBillsPage = lazy(() => import("@/pages/TenantBillsPage"))
const TenantComplaintsPage = lazy(() => import("@/pages/TenantComplaintsPage"))
const TenantCustomersPage = lazy(() => import("@/pages/TenantCustomersPage"))
const TenantLocationsPage = lazy(() => import("@/pages/TenantLocationsPage"))
const TenantStaffPage = lazy(() => import("@/pages/TenantStaffPage"))

/** The page for every address in navigation.ts. Every new page gets one line here. */
const PAGES: Record<string, ReactNode> = {
  "/dashboard": <DashboardPage />,
  "/bills": <BillsPage />,
  "/compare-providers": <CompareProvidersPage />,
  "/customer/bills": <CustomerBillsPage />,
  "/customer/complaints": <CustomerComplaintsPage />,
  "/customer/meters": <CustomerMetersPage />,
  "/customers": <CrmCustomersPage />,
  "/installations": <InstallationsPage />,
  "/invitations": <InvitationsPage />,
  "/invoices": <InvoicesPage />,
  "/locations": <LocationsPage />,
  "/meters": <MetersPage />,
  "/my-complaints": <MyComplaintsPage />,
  "/my-installations": <MyInstallationsPage />,
  "/portfolios": <PortfoliosPage />,
  "/providers": <ProvidersPage />,
  "/service-areas": <ServiceAreasPage />,
  "/staff": <PlatformStaffPage />,
  "/provider/bills": <TenantBillsPage />,
  "/provider/call-centres": <CallCentresPage />,
  "/provider/complaints": <TenantComplaintsPage />,
  "/provider/customers": <TenantCustomersPage />,
  "/provider/dashboard": <DashboardPage />,
  "/provider/invitations": <InvitationsPage />,
  "/provider/locations": <TenantLocationsPage />,
  "/provider/meter-types": <MeterTypesPage />,
  "/provider/staff": <TenantStaffPage />,
}

// Shows all shared components. Only for developers: it is not part of the finished website.
const ComponentsPage = import.meta.env.DEV ? lazy(() => import("@/pages/ComponentsPage")) : null

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route path="/login" element={<LoginPage key="platform" kind="platform" />} />
      <Route path="/tenant/login" element={<LoginPage key="tenant" kind="tenant" />} />
      {/* The backend writes these three addresses into the invitation emails */}
      <Route path="/register" element={<RegisterPage key="platform" kind="platform" />} />
      <Route path="/tenant/register" element={<RegisterPage key="staff" kind="staff" />} />
      <Route path="/tenant/register/poc" element={<RegisterPage key="poc" kind="poc" />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          {NAVIGATION.map((item) => (
            <Route
              key={item.path}
              path={item.path}
              element={<RequireRole roles={item.roles}>{PAGES[item.path]}</RequireRole>}
            />
          ))}
          <Route path="/profile" element={<RequireRole roles={PLATFORM_ROLES}><ProfilePage /></RequireRole>} />
          <Route path="/provider/profile" element={<RequireRole roles={PROVIDER_ROLES}><ProfilePage /></RequireRole>} />
        </Route>
        {ComponentsPage && <Route path="/dev/components" element={<Suspense><ComponentsPage /></Suspense>} />}
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
