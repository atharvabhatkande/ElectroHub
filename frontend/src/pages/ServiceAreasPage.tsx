import { useState } from "react"
import { useCurrentUser } from "@/auth/AuthContext"
import { getRoleLabel } from "@/auth/roles"
import type { Column } from "@/components/DataTable"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { PageHeader } from "@/components/PageHeader"
import { Button } from "@/components/ui/button"
import { AddServiceAreaDialog } from "@/features/locations/AddServiceAreaDialog"
import { isInLocation, LocationFilter, type LocationChoice } from "@/features/locations/LocationFilter"
import { OnlyHeadsHint } from "@/features/locations/OnlyHeadsHint"
import { useCities, useServiceAreas, type ServiceArea } from "@/features/locations/useLocations"
import { containsText } from "@/lib/format"

const COLUMNS: Column<ServiceArea>[] = [
  { header: "Person", cell: (row) => row.employeeEmail },
  { header: "Work", cell: (row) => getRoleLabel(row.serviceType) },
  { header: "Area", cell: (row) => row.areaName },
  { header: "City", cell: (row) => row.cityName },
  { header: "District", cell: (row) => row.districtName },
  { header: "State", cell: (row) => row.stateName },
]

/** Which technician or biller works in which area */
export default function ServiceAreasPage() {
  const user = useCurrentUser()
  const { data, error, refetch } = useServiceAreas()
  const cities = useCities()
  const [search, setSearch] = useState("")
  const [type, setType] = useState("")
  const [choice, setChoice] = useState<LocationChoice>({})
  const [isAdding, setIsAdding] = useState(false)

  const ownCities = cities.data?.filter((city) => city.cityHeadEmail === user.email)
  const rows = data?.filter(
    (row) => containsText(search, row.employeeEmail, row.areaName) && (!type || row.serviceType === type) && isInLocation(row, choice),
  )

  return (
    <>
      <PageHeader
        title="Service areas" description="Which technician or biller works in which area"
        actions={!!ownCities?.length && <Button onClick={() => setIsAdding(true)}>Add service area</Button>}
      />
      {ownCities?.length === 0 && <OnlyHeadsHint text="Only the head of a city can send people to its areas." />}
      <FilterBar>
        <SearchInput label="Search person or area" onSearch={setSearch} />
        <FilterSelect label="Work" value={type} onChange={setType} options={[{ value: "TECHNICIAN", label: "Technician" }, { value: "BILLER", label: "Biller" }]} />
        <LocationFilter value={choice} onChange={setChoice} />
      </FilterBar>
      <LocalTable
        key={search + type + JSON.stringify(choice)} columns={COLUMNS} rows={rows} getRowId={(row) => row.serviceAreaId}
        error={error} onRetry={() => void refetch()} emptyTitle="No service areas"
      />
      {isAdding && <AddServiceAreaDialog cities={ownCities ?? []} onClose={() => setIsAdding(false)} />}
    </>
  )
}
