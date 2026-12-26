import { useState } from "react"
import { useCurrentUser } from "@/auth/AuthContext"
import type { Column } from "@/components/DataTable"
import { FilterBar, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { Button } from "@/components/ui/button"
import { AddAreaDialog } from "@/features/locations/AddAreaDialog"
import { isInLocation, LocationFilter, type LocationChoice } from "@/features/locations/LocationFilter"
import { OnlyHeadsHint } from "@/features/locations/OnlyHeadsHint"
import { useAreas, useCities, type Area } from "@/features/locations/useLocations"
import { containsText } from "@/lib/format"

const COLUMNS: Column<Area>[] = [
  { header: "Area", cell: (area) => area.areaName },
  { header: "Pincode", cell: (area) => area.pincode },
  { header: "City", cell: (area) => area.cityName },
  { header: "District", cell: (area) => area.districtName },
  { header: "State", cell: (area) => area.stateName },
]

export function AreasTab() {
  const user = useCurrentUser()
  const { data, error, refetch } = useAreas()
  const cities = useCities()
  const [search, setSearch] = useState("")
  const [choice, setChoice] = useState<LocationChoice>({})
  const [isAdding, setIsAdding] = useState(false)

  const ownCities = cities.data?.filter((city) => city.cityHeadEmail === user.email)
  const rows = data?.filter((area) => containsText(search, area.areaName, area.pincode) && isInLocation(area, choice))

  return (
    <>
      <FilterBar>
        <SearchInput label="Search area or pincode" onSearch={setSearch} />
        <LocationFilter value={choice} onChange={setChoice} />
        {!!ownCities?.length && <Button className="sm:ml-auto" onClick={() => setIsAdding(true)}>Add area</Button>}
      </FilterBar>
      {ownCities?.length === 0 && <OnlyHeadsHint text="Only the head of a city can add areas to it." />}
      <LocalTable
        key={search + JSON.stringify(choice)} columns={COLUMNS} rows={rows} getRowId={(area) => area.areaId}
        error={error} onRetry={() => void refetch()} emptyTitle="No areas"
      />
      {isAdding && (
        <AddAreaDialog cities={ownCities?.map((city) => ({ value: city.cityId, label: `${city.cityName}, ${city.districtName}` })) ?? []} onClose={() => setIsAdding(false)} />
      )}
    </>
  )
}
