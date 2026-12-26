import { useState } from "react"
import { DataTable, type Column } from "@/components/DataTable"
import { FilterBar } from "@/components/Filters"
import { Pagination } from "@/components/Pagination"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select"
import { AssignTechnicianDialog } from "@/features/installations/AssignTechnicianDialog"
import { CustomerByEmailDialog } from "@/features/installations/CustomerByEmailDialog"
import { useAssignments } from "@/features/installations/useAssignments"
import type { City } from "@/features/locations/useLocations"
import { useApiQuery } from "@/hooks/useApiQuery"
import type { AllCustomerMeterConnectionResponse, ConnectionRequestResponse, MeterConnectionStatus, Page } from "@/types/api"

export type Connection = {
  connectionId: number
  customerName: string
  customerEmail: string
  areaName: string
  meterType: string
  /** The job of the technician. Missing if this city head has not sent anybody. */
  assignment?: ConnectionRequestResponse
}

/** Requested or installed meters of one city */
export function RequestsTab({ city, tenantId }: { city: City; tenantId: string }) {
  const [status, setStatus] = useState<MeterConnectionStatus>("PENDING")
  const [page, setPage] = useState(0)
  const [assigning, setAssigning] = useState<Connection>()
  const [shownEmail, setShownEmail] = useState<string>()
  // This endpoint calls the parameter "pageNo"
  const { data, error, refetch } = useApiQuery<Page<AllCustomerMeterConnectionResponse>>("/platform/city-head/all", {
    tenantId, cityName: city.cityName, connectionStatus: status, pageNo: page, size: 10, name: "id", sortDirection: "desc",
  })
  // The list does not say if a technician was sent, so the two answers are joined here
  const assignments = useAssignments(tenantId)
  const rows =
    data &&
    assignments.data &&
    data.data
      .flatMap(({ customerName, customerEmail, meters }) =>
        meters.map((meter): Connection => ({
          connectionId: meter.customerMeterConnectionId, customerName, customerEmail, areaName: meter.customerArea, meterType: meter.meterType,
          assignment: assignments.data.find((other) => other.customerMeterConnectionId === meter.customerMeterConnectionId),
        })),
      )
      .toSorted((a, b) => b.connectionId - a.connectionId)

  const columns: Column<Connection>[] = [
    { header: "Customer", cell: (row) => <>{row.customerName}<span className="text-muted-foreground block text-xs">{row.customerEmail}</span></> },
    { header: "Area", cell: (row) => row.areaName },
    { header: "Meter type", cell: (row) => row.meterType },
    { header: "Technician", cell: (row) => row.assignment?.technicianName ?? <span className="text-muted-foreground">None</span> },
    { header: "Status", cell: (row) => <StatusBadge status={status === "PENDING" && row.assignment ? "ASSIGNED" : status} /> },
    {
      header: "Actions",
      cell: (row) => (
        <span className="flex gap-2">
          <Button size="sm" variant="outline" aria-label={`Details of ${row.customerEmail}`} onClick={() => setShownEmail(row.customerEmail)}>Details</Button>
          {status === "PENDING" && (
            <Button size="sm" variant={row.assignment ? "ghost" : "default"} aria-label={`${row.assignment ? "Change" : "Send"} technician for ${row.customerEmail}`} onClick={() => setAssigning(row)}>
              {row.assignment ? "Change technician" : "Send technician"}
            </Button>
          )}
        </span>
      ),
    },
  ]

  return (
    <>
      <FilterBar>
        <NativeSelect aria-label="Status" value={status} onChange={(event) => { setStatus(event.target.value as MeterConnectionStatus); setPage(0) }}>
          <NativeSelectOption value="PENDING">Waiting for a meter</NativeSelectOption>
          <NativeSelectOption value="INSTALLED">Installed</NativeSelectOption>
        </NativeSelect>
      </FilterBar>
      <div className="space-y-3">
        <DataTable
          columns={columns} rows={rows} getRowId={(row) => row.connectionId} error={error ?? assignments.error}
          onRetry={() => { void refetch(); void assignments.refetch() }}
          emptyTitle={status === "PENDING" ? "No meter is waiting" : "No meter is installed yet"}
          emptyText={`In ${city.cityName}. If you miss a customer, check that the provider writes the city, district and state as you do.`}
        />
        {data && !error && <Pagination page={data} onPageChange={setPage} />}
      </div>
      {assigning && <AssignTechnicianDialog connection={assigning} city={city} tenantId={tenantId} onClose={() => setAssigning(undefined)} />}
      {shownEmail && <CustomerByEmailDialog email={shownEmail} tenantId={tenantId} onClose={() => setShownEmail(undefined)} />}
    </>
  )
}
