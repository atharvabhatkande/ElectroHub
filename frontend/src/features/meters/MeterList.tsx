import { useState } from "react"
import type { Column } from "@/components/DataTable"
import { FilterBar, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { getAddressText } from "@/features/customers/CustomerDetails"
import { useMeters } from "@/features/meters/useMeters"
import { containsText, formatDate } from "@/lib/format"
import type { CustomerMeterResponseForBill } from "@/types/api"

type MeterListProps = { tenantId: string; areaName: string; onOpen: (meterNo: string) => void }

export function MeterList({ tenantId, areaName, onOpen }: MeterListProps) {
  const { data, error, refetch } = useMeters(tenantId, areaName)
  const [search, setSearch] = useState("")
  const rows = data?.filter(({ meter, customerName, customerEmail, address }) =>
    containsText(search, meter.customerMeterNo, customerName, customerEmail, getAddressText(address)),
  )

  // The button is in the second column, so it is visible on a phone without scrolling sideways
  const columns: Column<CustomerMeterResponseForBill>[] = [
    {
      header: "Customer", className: "min-w-44 whitespace-normal",
      cell: ({ customerName, address }) => <><span className="font-medium">{customerName}</span><span className="text-muted-foreground block text-xs">{getAddressText(address)}</span></>,
    },
    { header: "Actions", cell: ({ meter }) => <Button size="sm" aria-label={`Open meter ${meter.customerMeterNo}`} onClick={() => onOpen(meter.customerMeterNo)}>Open</Button> },
    { header: "Meter number", cell: ({ meter }) => meter.customerMeterNo },
    { header: "Meter type", cell: ({ meter }) => meter.meterType },
    { header: "Installed", cell: ({ meter }) => formatDate(meter.installationDate) },
    { header: "Status", cell: ({ meter }) => <StatusBadge status={meter.meterStatus} /> },
  ]

  return (
    <>
      <FilterBar><SearchInput label="Search meter, customer or address" onSearch={setSearch} /></FilterBar>
      <LocalTable
        key={search} columns={columns} rows={rows} getRowId={({ meter }) => meter.customerMeterNo} error={error} onRetry={() => void refetch()}
        emptyTitle="No meters found"
        emptyText={`Installed meters in ${areaName} appear here. If you miss one, check that the provider writes the area, city, district and state as the service company does.`}
      />
    </>
  )
}
