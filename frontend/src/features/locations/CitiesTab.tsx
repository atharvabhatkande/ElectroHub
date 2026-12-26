import { useState } from "react"
import { useCurrentUser } from "@/auth/AuthContext"
import type { Column } from "@/components/DataTable"
import { FilterBar, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { Button } from "@/components/ui/button"
import { AddLocationDialog } from "@/features/locations/AddLocationDialog"
import { ChangeHeadDialog } from "@/features/locations/ChangeHeadDialog"
import { HeadCell } from "@/features/locations/HeadCell"
import { isInLocation, LocationFilter, type LocationChoice } from "@/features/locations/LocationFilter"
import { OnlyHeadsHint } from "@/features/locations/OnlyHeadsHint"
import { useCities, useDistricts, type City } from "@/features/locations/useLocations"
import { containsText } from "@/lib/format"

export function CitiesTab() {
  const user = useCurrentUser()
  const { data, error, refetch } = useCities()
  const districts = useDistricts()
  const [search, setSearch] = useState("")
  const [choice, setChoice] = useState<LocationChoice>({})
  const [isAdding, setIsAdding] = useState(false)
  const [changing, setChanging] = useState<City>()

  const ownDistricts = districts.data?.filter((district) => district.districtHeadEmail === user.email)
  const rows = data?.filter((city) => containsText(search, city.cityName, city.cityHeadEmail) && isInLocation(city, choice))

  const columns: Column<City>[] = [
    { header: "City", cell: (city) => city.cityName },
    { header: "District", cell: (city) => city.districtName },
    { header: "State", cell: (city) => city.stateName },
    { header: "Head", cell: (city) => <HeadCell email={city.cityHeadEmail} headRole="CITY_HEAD" /> },
  ]
  if (ownDistricts?.length) {
    columns.push({
      header: "Actions",
      cell: (city) =>
        city.districtHeadEmail === user.email && (
          <Button size="sm" variant="outline" aria-label={`Change head of ${city.cityName}`} onClick={() => setChanging(city)}>Change head</Button>
        ),
    })
  }

  return (
    <>
      <FilterBar>
        <SearchInput label="Search city or head" onSearch={setSearch} />
        <LocationFilter value={choice} onChange={setChoice} levels={["state", "district"]} />
        {!!ownDistricts?.length && <Button className="sm:ml-auto" onClick={() => setIsAdding(true)}>Add city</Button>}
      </FilterBar>
      {ownDistricts?.length === 0 && <OnlyHeadsHint text="Only the head of a district can add cities to it or change their heads." />}
      <LocalTable
        key={search + JSON.stringify(choice)} columns={columns} rows={rows} getRowId={(city) => city.cityId}
        error={error} onRetry={() => void refetch()} emptyTitle="No cities"
      />
      {isAdding && (
        <AddLocationDialog
          kind="city" onClose={() => setIsAdding(false)}
          parents={ownDistricts?.map((district) => ({ value: district.districtId, label: `${district.districtName}, ${district.state.stateName}` }))}
        />
      )}
      {changing && (
        <ChangeHeadDialog kind="city" id={changing.cityId} name={changing.cityName} currentHead={changing.cityHeadEmail} onClose={() => setChanging(undefined)} />
      )}
    </>
  )
}
