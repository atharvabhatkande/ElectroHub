import { useState } from "react"
import type { Column } from "@/components/DataTable"
import { FilterBar, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { Button } from "@/components/ui/button"
import { MeterTypeDialog } from "@/features/meterTypes/MeterTypeDialog"
import { useAllLists } from "@/hooks/useApiQuery"
import { containsText, formatMoney, formatRate } from "@/lib/format"
import type { MeterTypeResponse } from "@/types/api"

/** The kinds of meters that the provider offers, with their prices */
export default function MeterTypesPage() {
  const { data, error, refetch } = useAllLists<MeterTypeResponse, MeterTypeResponse>("/tenant/meter-type/page/{page}", (types) => types)
  const [search, setSearch] = useState("")
  const [isAdding, setIsAdding] = useState(false)
  const [changing, setChanging] = useState<MeterTypeResponse>()

  const columns: Column<MeterTypeResponse>[] = [
    { header: "Name", cell: (type) => type.meterTypeName },
    { header: "Description", className: "min-w-48 whitespace-normal", cell: (type) => type.description },
    { header: "Rate", className: "tabular-nums", cell: (type) => formatRate(type.ratePerUnit) },
    { header: "Fixed charge per bill", className: "tabular-nums", cell: (type) => formatMoney(type.fixedCharge) },
    { header: "Photos per reading", cell: (type) => (type.photosRequired === 0 ? "None" : `${type.photosRequired}, ${type.photosInterval} s apart`) },
    { header: "Actions", cell: (type) => <Button size="sm" variant="outline" aria-label={`Change ${type.meterTypeName}`} onClick={() => setChanging(type)}>Change</Button> },
  ]

  return (
    <>
      <PageHeader title="Meter types" description="Meters that customers can choose, and their rates" actions={<Button onClick={() => setIsAdding(true)}>Add meter type</Button>} />
      <div className="mb-4">
        <Message type="info">
          Your organisation sets these rates, and new electricity bills are calculated with them. A change does not alter existing bills. They are not official government tariffs.
        </Message>
      </div>
      <FilterBar><SearchInput label="Search meter type" onSearch={setSearch} /></FilterBar>
      <LocalTable
        key={search} columns={columns} rows={data?.filter((type) => containsText(search, type.meterTypeName, type.description))} getRowId={(type) => type.meterTypeId}
        error={error} onRetry={() => void refetch()} emptyTitle="No meter types" emptyText="Customers can request a meter only after you have added a meter type."
      />
      {isAdding && <MeterTypeDialog onClose={() => setIsAdding(false)} />}
      {changing && <MeterTypeDialog meterType={changing} onClose={() => setChanging(undefined)} />}
    </>
  )
}
