import { useState } from "react"
import { useCurrentUser } from "@/auth/AuthContext"
import type { Column } from "@/components/DataTable"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { PageHeader } from "@/components/PageHeader"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { getAddressText } from "@/features/customers/CustomerDetails"
import { InstallMeterDialog } from "@/features/installations/InstallMeterDialog"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import { useAllPages } from "@/hooks/useApiQuery"
import { containsText } from "@/lib/format"
import type { CustomerDetailsForInstallation } from "@/types/api"

/** Technician: meters to install, and the finished ones */
export default function MyInstallationsPage() {
  const choice = useChosenProvider()
  const tenantId = choice.provider?.tenantId
  return (
    <>
      <PageHeader title="Installations" description="Meters that you should install" />
      <ProviderChoice choice={choice} />
      {tenantId && <InstallationsOfProvider key={tenantId} tenantId={tenantId} />}
    </>
  )
}

function InstallationsOfProvider({ tenantId }: { tenantId: string }) {
  const user = useCurrentUser()
  const { data, error, refetch } = useAllPages<CustomerDetailsForInstallation>(`/platform/technician/${user.id}`, { tenantId })
  const [search, setSearch] = useState("")
  const [status, setStatus] = useState("ASSIGNED")
  const [installing, setInstalling] = useState<CustomerDetailsForInstallation>()
  const rows = data?.filter(
    (job) => containsText(search, job.customerName, job.customerEmail, getAddressText(job.address)) && (!status || job.requestStatus === status),
  )

  // The button is in the second column, so it is visible on a phone without scrolling sideways
  const columns: Column<CustomerDetailsForInstallation>[] = [
    {
      header: "Customer", className: "min-w-44 whitespace-normal",
      cell: (job) => <><span className="font-medium">{job.customerName}</span><span className="text-muted-foreground block text-xs">{getAddressText(job.address)}</span></>,
    },
    {
      header: "Work",
      cell: (job) =>
        job.requestStatus === "ASSIGNED" ? (
          <Button size="sm" aria-label={`Install meter for ${job.customerName}`} onClick={() => setInstalling(job)}>Install</Button>
        ) : (
          <StatusBadge status={job.requestStatus} />
        ),
    },
    { header: "Meter type", cell: (job) => job.meterType },
    { header: "Email", cell: (job) => job.customerEmail },
  ]

  return (
    <>
      <FilterBar>
        <SearchInput label="Search customer or address" onSearch={setSearch} />
        <FilterSelect label="Status" value={status} onChange={setStatus} options={[{ value: "ASSIGNED", label: "To do" }, { value: "COMPLETED", label: "Completed" }]} />
      </FilterBar>
      <LocalTable
        key={search + status} columns={columns} rows={rows} getRowId={(job) => job.meterConnectionRequestId} error={error} onRetry={() => void refetch()}
        emptyTitle={status === "ASSIGNED" ? "Nothing to install" : "No installations"} emptyText="A city head sends you to customers. Also check your other providers."
      />
      {installing && <InstallMeterDialog job={installing} tenantId={tenantId} onClose={() => setInstalling(undefined)} />}
    </>
  )
}
