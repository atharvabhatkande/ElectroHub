import { useState } from "react"
import type { Column } from "@/components/DataTable"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { StatusBadge } from "@/components/StatusBadge"
import { useAssignments } from "@/features/installations/useAssignments"
import { containsText, formatDateTime } from "@/lib/format"
import type { ConnectionRequestResponse } from "@/types/api"

const COLUMNS: Column<ConnectionRequestResponse>[] = [
  { header: "Customer", cell: (job) => job.customerEmail },
  { header: "Technician", cell: (job) => job.technicianName },
  { header: "Status", cell: (job) => <StatusBadge status={job.requestStatus} /> },
  { header: "Sent", cell: (job) => formatDateTime(job.assignedAt) },
  { header: "Installed", cell: (job) => (job.completedAt ? formatDateTime(job.completedAt) : "Not yet") },
]

/** All jobs that this city head has given, open and finished */
export function AssignedTab({ tenantId }: { tenantId: string }) {
  const { data, error, refetch } = useAssignments(tenantId)
  const [search, setSearch] = useState("")
  const [status, setStatus] = useState("")
  const rows = data?.filter((job) => containsText(search, job.customerEmail, job.technicianName) && (!status || job.requestStatus === status))
  return (
    <>
      <FilterBar>
        <SearchInput label="Search customer or technician" onSearch={setSearch} />
        <FilterSelect label="Status" value={status} onChange={setStatus} options={[{ value: "ASSIGNED", label: "Assigned" }, { value: "COMPLETED", label: "Completed" }]} />
      </FilterBar>
      <LocalTable
        key={search + status} columns={COLUMNS} rows={rows} getRowId={(job) => job.requestId} error={error} onRetry={() => void refetch()}
        emptyTitle="No jobs" emptyText="Jobs appear here after you have sent a technician."
      />
    </>
  )
}
