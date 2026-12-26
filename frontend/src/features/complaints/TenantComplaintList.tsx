import { useState } from "react"
import { CALL_CENTRE_ROLES, getRoleLabel } from "@/auth/roles"
import { DataTable, type Column, type Sort } from "@/components/DataTable"
import { FilterBar, FilterSelect } from "@/components/Filters"
import { Pagination } from "@/components/Pagination"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { COMPLAINT_STATUSES } from "@/features/complaints/complaintRules"
import { useApiQuery } from "@/hooks/useApiQuery"
import { formatDateTime } from "@/lib/format"
import type { ComplaintResponse, Page } from "@/types/api"

const LEVELS = CALL_CENTRE_ROLES.toReversed().map((role) => ({ value: role, label: getRoleLabel(role) }))

type TenantComplaintListProps = { customerId?: string; startStatus?: string; onOpen: (complaintId: number) => void }

/** Complaints of a provider. The backend leaves out areas that a person of the call centre does not have. */
export function TenantComplaintList({ customerId, startStatus = "", onOpen }: TenantComplaintListProps) {
  const [page, setPage] = useState(0)
  const [status, setStatus] = useState(COMPLAINT_STATUSES.some(({ value }) => value === startStatus) ? startStatus : "")
  const [level, setLevel] = useState("")
  const [sort, setSort] = useState<Sort>({ name: "createdAt", sortDirection: "desc" })
  const { data, error, refetch } = useApiQuery<Page<ComplaintResponse>>("/tenant/complaint", {
    page, size: 10, ...sort, customerId, status: status || undefined, handlerRole: level || undefined,
  })

  const columns: Column<ComplaintResponse>[] = [
    { header: "Problem", className: "min-w-48 max-w-80 whitespace-normal", cell: (complaint) => <span className="line-clamp-2 wrap-anywhere">{complaint.description}</span> },
    {
      header: "Actions",
      cell: ({ complaintId }) => <Button size="sm" variant="outline" aria-label={`Open complaint ${complaintId}`} onClick={() => onOpen(complaintId)}>Open</Button>,
    },
    { header: "Status", cell: (complaint) => <StatusBadge status={complaint.status} /> },
    { header: "Waits for", cell: (complaint) => (complaint.status === "RESOLVED" ? "Nobody" : getRoleLabel(complaint.handlerRole)) },
    { header: "Customer", cell: (complaint) => complaint.customerName },
    { header: "Area", cell: (complaint) => complaint.area },
    { header: "Technician", cell: (complaint) => complaint.technicianName ?? <span className="text-muted-foreground">None</span> },
    { header: "Created", sortField: "createdAt", cell: (complaint) => formatDateTime(complaint.createdAt) },
  ]

  return (
    <>
      <FilterBar>
        <FilterSelect label="Status" value={status} options={COMPLAINT_STATUSES} onChange={(value) => { setStatus(value); setPage(0) }} />
        <FilterSelect label="Level" value={level} options={LEVELS} onChange={(value) => { setLevel(value); setPage(0) }} />
      </FilterBar>
      <div className="space-y-3">
        <DataTable
          columns={columns} rows={data?.data} getRowId={(complaint) => complaint.complaintId} error={error} onRetry={() => void refetch()}
          emptyTitle="No complaints found" emptyText="Customers report problems in their own portal." sort={sort} onSortChange={(newSort) => { setSort(newSort); setPage(0) }}
        />
        {data && !error && <Pagination page={data} onPageChange={setPage} />}
      </div>
    </>
  )
}
