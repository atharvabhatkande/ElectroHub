import { useCurrentUser } from "@/auth/AuthContext"
import { CALL_CENTRE_ROLES } from "@/auth/roles"
import { StatusBadge } from "@/components/StatusBadge"
import { COMPLAINT_STATUSES } from "@/features/complaints/complaintRules"
import { BillsByMonth } from "@/features/dashboard/BillsByMonth"
import { BarChart } from "@/features/dashboard/Charts"
import { DashboardCard, LinkList } from "@/features/dashboard/DashboardParts"
import { useApiQuery, useTotals } from "@/hooks/useApiQuery"
import type { ComplaintResponse, Page } from "@/types/api"

const STATUS_FILTERS = COMPLAINT_STATUSES.map(({ value }) => ({ status: value }))

/** Provider staff: complaints and bills. The backend limits the complaints of the call centre to the assigned areas. */
export function ProviderOverview() {
  const { role, locations } = useCurrentUser()
  const isCallCentre = CALL_CENTRE_ROLES.includes(role)
  // Without an area the backend answers with 0 complaints. That would look like "no problems", so the cards explain it instead.
  const hasNoArea = isCallCentre && locations.length === 0
  const totals = useTotals("/tenant/complaint", STATUS_FILTERS, !hasNoArea)
  const latest = useApiQuery<Page<ComplaintResponse>>("/tenant/complaint", { page: 0, size: 5, name: "createdAt", sortDirection: "desc" }, !hasNoArea)
  const noAreaText = hasNoArea && "No areas are assigned to you yet, so you see no complaints."
  const description = isCallCentre && !hasNoArea ? `Your areas: ${locations.map(({ name }) => name).join(", ")}` : undefined
  return (
    <div className="grid items-start gap-6 lg:grid-cols-2">
      <DashboardCard title="Complaints by status" description={description} error={totals.error} onRetry={totals.refetch} isLoading={!hasNoArea && !totals.totals} emptyText={noAreaText}>
        <BarChart
          label="Complaints by status"
          bars={COMPLAINT_STATUSES.map(({ value, label }, index) => ({ label, value: totals.totals?.[index] ?? 0, path: `/provider/complaints?status=${value}` }))}
        />
      </DashboardCard>
      <BillsByMonth url="/tenant/bill" description="All customers, last six months" />
      <DashboardCard
        title="Latest complaints" description={description} error={latest.error} onRetry={() => void latest.refetch()} isLoading={!hasNoArea && !latest.data}
        emptyText={noAreaText || (latest.data?.totalElements === 0 && "Nobody has reported a problem.")}
      >
        <LinkList
          items={(latest.data?.data ?? []).map(({ complaintId, description: problem, customerName, area, status }) => ({
            id: complaintId, path: `/provider/complaints?complaint=${complaintId}`, title: problem, text: `${customerName}, ${area}`, status: <StatusBadge status={status} />,
          }))}
        />
      </DashboardCard>
    </div>
  )
}
