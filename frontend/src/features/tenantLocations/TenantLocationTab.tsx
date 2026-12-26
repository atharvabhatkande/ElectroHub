import { useState } from "react"
import type { Column } from "@/components/DataTable"
import { FilterBar, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { Button } from "@/components/ui/button"
import { isInLocation } from "@/features/locations/LocationFilter"
import { PlaceFilter } from "@/features/places/PlaceFilter"
import { LEVEL_LABEL, LEVELS, NO_PLACE, type Level, type PlaceRow } from "@/features/places/places"
import { AddTenantLocationDialog } from "@/features/tenantLocations/AddTenantLocationDialog"
import { useTenantPlaces } from "@/features/tenantLocations/useTenantLocations"
import { containsText } from "@/lib/format"

const PLURAL: Record<Level, string> = { state: "states", district: "districts", city: "cities", area: "areas" }

/** List of one level, for example all cities. The four levels differ only in the number of columns and filters. */
export function TenantLocationTab({ level }: { level: Level }) {
  const { data, error, refetch } = useTenantPlaces(level)
  const [search, setSearch] = useState("")
  const [place, setPlace] = useState(NO_PLACE)
  const [isAdding, setIsAdding] = useState(false)

  const largerLevels = LEVELS.slice(0, LEVELS.indexOf(level))
  const rows = data?.filter((row) => containsText(search, row[`${level}Name`], row.pincode) && isInLocation(row, place))

  const columns: Column<PlaceRow>[] = [level, ...largerLevels.toReversed()].map((shown) => ({
    header: LEVEL_LABEL[shown],
    cell: (row) => row[`${shown}Name`],
  }))
  if (level === "area") columns.splice(1, 0, { header: "Pincode", cell: (row) => row.pincode })

  return (
    <>
      <FilterBar>
        <SearchInput label={level === "area" ? "Search area or pincode" : `Search ${level}`} onSearch={setSearch} />
        <PlaceFilter rows={data} levels={largerLevels} value={place} onChange={setPlace} />
        <Button className="sm:ml-auto" onClick={() => setIsAdding(true)}>Add {level}</Button>
      </FilterBar>
      <LocalTable
        key={search + JSON.stringify(place)} columns={columns} rows={rows} getRowId={(row) => row[`${level}Id`] ?? ""}
        error={error} onRetry={() => void refetch()} emptyTitle={`No ${PLURAL[level]}`}
        emptyText={level === "state" ? undefined : `Add the ${largerLevels.at(-1)} first, then the ${level}.`}
      />
      {isAdding && <AddTenantLocationDialog level={level} onClose={() => setIsAdding(false)} />}
    </>
  )
}
