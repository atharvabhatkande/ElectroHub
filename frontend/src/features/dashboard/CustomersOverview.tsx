import { useCurrentUser } from "@/auth/AuthContext"
import { NumberCard } from "@/features/dashboard/CountCard"
import { DashboardCard, LinkList, NumberGrid } from "@/features/dashboard/DashboardParts"
import { useAssignments } from "@/features/installations/useAssignments"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import { useApiQuery, useTotals } from "@/hooks/useApiQuery"
import type { CustomerResponse, Page } from "@/types/api"

/** Customers of one provider for CRM agents and heads. A city head also sees the installations. */
export function CustomersOverview() {
  const { role } = useCurrentUser()
  const choice = useChosenProvider({ useFirst: true })
  const tenantId = choice.provider?.tenantId
  return (
    <section aria-label="Customers and installations">
      <ProviderChoice choice={choice} />
      {tenantId && (
        <div className="space-y-6">
          {role === "CITY_HEAD" && <InstallationNumbers tenantId={tenantId} />}
          <NewestCustomers tenantId={tenantId} />
        </div>
      )}
    </section>
  )
}

function NewestCustomers({ tenantId }: { tenantId: string }) {
  const isAgent = useCurrentUser().role === "CRM_AGENT"
  const { data, error, refetch } = useApiQuery<Page<CustomerResponse>>("/platform/crm/customer", { tenantId, page: 0, size: 5, name: "id", sortDirection: "desc" })
  return (
    <DashboardCard
      title={data ? `Customers: ${data.totalElements}` : "Customers"}
      description={isAgent ? "Customers you added or invited, the newest first" : "Customers in your places, the newest first"}
      error={error} onRetry={() => void refetch()} isLoading={!data} emptyText={data?.totalElements === 0 && "No customers at this provider yet."}
    >
      <LinkList
        items={(data?.data ?? []).map(({ customerId, customerName, customerEmail }) => ({
          id: customerId, title: customerName, text: customerEmail, path: `/customers?${new URLSearchParams({ provider: tenantId, customer: String(customerId) })}`,
        }))}
      />
    </DashboardCard>
  )
}

function InstallationNumbers({ tenantId }: { tenantId: string }) {
  const cities = useCurrentUser().locations.filter(({ type }) => type === "CITY")
  // One request for each own city. This endpoint calls the page parameter "pageNo".
  const getFilters = (connectionStatus: string) => cities.map(({ name }) => ({ tenantId, cityName: name, connectionStatus, pageNo: 0 }))
  const waiting = useTotals("/platform/city-head/all", getFilters("PENDING"))
  const installed = useTotals("/platform/city-head/all", getFilters("INSTALLED"))
  const jobs = useAssignments(tenantId)
  const sum = (totals?: number[]) => totals?.reduce((total, value) => total + value, 0)
  const path = `/installations?provider=${tenantId}`
  return (
    <NumberGrid>
      <NumberCard label="Customers waiting for a meter" path={path} value={sum(waiting.totals)} error={waiting.error} />
      <NumberCard label="Installed meters" path={path} value={sum(installed.totals)} error={installed.error} />
      <NumberCard label="My open technician jobs" path={path} value={jobs.data?.filter(({ requestStatus }) => requestStatus === "ASSIGNED").length} error={jobs.error} />
      <NumberCard label="My finished technician jobs" path={path} value={jobs.data?.filter(({ requestStatus }) => requestStatus === "COMPLETED").length} error={jobs.error} />
    </NumberGrid>
  )
}
