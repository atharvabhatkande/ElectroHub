import { useState } from "react"
import { useSearchParams } from "react-router"
import { DataTable, type Column } from "@/components/DataTable"
import { Detail, Details } from "@/components/Details"
import { FilterBar, FilterSelect } from "@/components/Filters"
import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { Pagination } from "@/components/Pagination"
import { ErrorState } from "@/components/States"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { Card, CardContent } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { COMPLAINT_STATUSES, STATUS_TEXT } from "@/features/complaints/complaintRules"
import { NewComplaintDialog } from "@/features/complaints/NewComplaintDialog"
import { useOwnMeters } from "@/features/meters/useOwnMeters"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import { useApiQuery } from "@/hooks/useApiQuery"
import { formatDateTime } from "@/lib/format"
import type { ComplaintResponse, Page } from "@/types/api"

/** Customer: report a problem and follow it. ?complaint=5 shows one complaint. */
export default function CustomerComplaintsPage() {
  const choice = useChosenProvider()
  const [searchParams, setSearchParams] = useSearchParams()
  const tenantId = choice.provider?.tenantId
  const complaintId = searchParams.get("complaint")

  if (tenantId && complaintId) return <OwnComplaint tenantId={tenantId} complaintId={complaintId} onBack={() => setSearchParams({ provider: tenantId })} />
  return (
    <>
      <PageHeader title="My complaints" description="Report a problem with your meter and follow it" />
      <ProviderChoice choice={choice} />
      {tenantId && <OwnComplaints key={tenantId} tenantId={tenantId} onOpen={(id) => setSearchParams({ provider: tenantId, complaint: String(id) })} />}
    </>
  )
}

function OwnComplaints({ tenantId, onOpen }: { tenantId: string; onOpen: (complaintId: number) => void }) {
  const meters = useOwnMeters(tenantId)
  const [page, setPage] = useState(0)
  const [status, setStatus] = useState("")
  const [isAdding, setIsAdding] = useState(false)
  const { data, error, refetch } = useApiQuery<Page<ComplaintResponse>>("/platform/customer/complaints", { tenantId, page, size: 10, status: status || undefined })
  const hasNoMeter = meters.data?.length === 0

  const columns: Column<ComplaintResponse>[] = [
    { header: "Problem", className: "min-w-44 max-w-80 whitespace-normal", cell: (complaint) => <span className="line-clamp-2 wrap-anywhere">{complaint.description}</span> },
    { header: "Status", cell: (complaint) => <StatusBadge status={complaint.status} /> },
    {
      header: "Actions",
      cell: ({ complaintId }) => <Button size="sm" variant="outline" aria-label={`Details of complaint ${complaintId}`} onClick={() => onOpen(complaintId)}>Details</Button>,
    },
    { header: "Meter", cell: (complaint) => complaint.meterNo },
    { header: "Sent", cell: (complaint) => formatDateTime(complaint.createdAt) },
  ]

  return (
    <>
      {hasNoMeter && <div className="mb-4"><Message type="info">You have no installed meter at this provider yet. A complaint always belongs to an installed meter.</Message></div>}
      <FilterBar>
        <Button disabled={!meters.data || hasNoMeter} onClick={() => setIsAdding(true)}>Report a problem</Button>
        <FilterSelect label="Status" value={status} options={COMPLAINT_STATUSES} onChange={(value) => { setStatus(value); setPage(0) }} />
      </FilterBar>
      <div className="space-y-3">
        <DataTable
          columns={columns} rows={data?.data} getRowId={(complaint) => complaint.complaintId} error={error ?? meters.error}
          onRetry={() => { void refetch(); void meters.refetch() }} emptyTitle="No complaints" emptyText={status ? "None has this status." : "We hope it stays that way."}
        />
        {data && !error && <Pagination page={data} onPageChange={setPage} />}
      </div>
      {isAdding && meters.data && <NewComplaintDialog tenantId={tenantId} meters={meters.data} onClose={() => setIsAdding(false)} />}
    </>
  )
}

function OwnComplaint({ tenantId, complaintId, onBack }: { tenantId: string; complaintId: string; onBack: () => void }) {
  const { data: complaint, error, refetch } = useApiQuery<ComplaintResponse>(`/platform/customer/complaints/${encodeURIComponent(complaintId)}`, { tenantId })
  return (
    <>
      <PageHeader title={`Complaint ${complaintId}`} actions={<Button variant="outline" onClick={onBack}>All complaints</Button>} />
      {error ? (
        <ErrorState error={error} onRetry={() => void refetch()} />
      ) : !complaint ? (
        <Skeleton className="h-64" />
      ) : (
        <Card>
          <CardContent className="space-y-5">
            <div className="flex flex-wrap items-center gap-3">
              <StatusBadge status={complaint.status} />
              <p className="text-sm">{STATUS_TEXT[complaint.status]}</p>
            </div>
            <p className="text-sm whitespace-pre-line wrap-anywhere">{complaint.description}</p>
            <Details>
              <Detail label="Sent">{formatDateTime(complaint.createdAt)}</Detail>
              <Detail label="Meter">{complaint.meterNo} in {complaint.area}</Detail>
              <Detail label="Technician">{complaint.technicianName ?? "Nobody yet"}</Detail>
              {complaint.resolvedAt && <Detail label="Closed">{formatDateTime(complaint.resolvedAt)}</Detail>}
              {complaint.resolutionNote && <Detail label="Note of the provider">{complaint.resolutionNote}</Detail>}
            </Details>
          </CardContent>
        </Card>
      )}
    </>
  )
}
