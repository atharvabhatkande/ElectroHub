import { useCurrentUser } from "@/auth/AuthContext"
import { getRoleLabel, HEAD_ROLES, isMoreSenior, MANAGEMENT_ROLES, PLATFORM_ROLES } from "@/auth/roles"
import { BarChart } from "@/features/dashboard/Charts"
import { CustomersOverview } from "@/features/dashboard/CustomersOverview"
import { DashboardCard } from "@/features/dashboard/DashboardParts"
import { ALL_INVOICES_URL, toInvoices } from "@/features/invoices/invoices"
import { useAllPages, useTotals } from "@/hooks/useApiQuery"
import type { AllTenantBillingResponse } from "@/types/api"

/** Management: staff and invoices. Heads: staff of their places, customers and, for a city head, installations. Sales have only the numbers above. */
export function AdministrationOverview() {
  const { role } = useCurrentUser()
  const isManagement = MANAGEMENT_ROLES.includes(role)
  const isHead = HEAD_ROLES.includes(role)
  return (
    <>
      {(isManagement || isHead) && (
        <div className="grid items-start gap-6 lg:grid-cols-2">
          <StaffByRole />
          {isManagement && <InvoicesByStatus />}
        </div>
      )}
      {isHead && <CustomersOverview />}
    </>
  )
}

function StaffByRole() {
  const user = useCurrentUser()
  const roles = PLATFORM_ROLES.filter((role) => role !== "CUSTOMER" && isMoreSenior(user.role, role))
  const { totals, error, refetch } = useTotals("/platform/staff", roles.map((role) => ({ role })))
  return (
    <DashboardCard title="Staff by role" description="People you can see on the staff page" error={error} onRetry={refetch} isLoading={!totals}>
      <BarChart label="Staff by role" bars={roles.map((role, index) => ({ label: getRoleLabel(role), value: totals?.[index] ?? 0 }))} />
    </DashboardCard>
  )
}

function InvoicesByStatus() {
  const { data, error, refetch } = useAllPages<AllTenantBillingResponse>(ALL_INVOICES_URL)
  const invoices = toInvoices(data ?? [])
  const count = (status: string) => invoices.filter(({ billingStatus }) => billingStatus === status).length
  return (
    <DashboardCard
      title="Provider invoices by status" description="All invoices to the electricity providers" error={error} onRetry={() => void refetch()}
      isLoading={!data} emptyText={invoices.length === 0 && "There are no invoices yet."}
    >
      <BarChart
        label="Provider invoices by status"
        bars={[{ label: "Pending", value: count("PENDING") }, { label: "Due", value: count("DUE") }, { label: "Paid", value: count("PAID") }].map((bar) => ({ ...bar, path: "/invoices" }))}
      />
    </DashboardCard>
  )
}
