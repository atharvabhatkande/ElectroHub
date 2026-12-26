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
import { useDistricts, useLocationAccess, useStates } from "@/features/locations/useLocations"
import { containsText } from "@/lib/format"
import type { DistrictResponse } from "@/types/api"

export function DistrictsTab() {
  const user = useCurrentUser()
  const { seesStates } = useLocationAccess()
  const { data, error, refetch } = useDistricts()
  const states = useStates()
  const [search, setSearch] = useState("")
  const [choice, setChoice] = useState<LocationChoice>({})
  const [isAdding, setIsAdding] = useState(false)
  const [changing, setChanging] = useState<DistrictResponse>()

  // Only the head of a state may change something in it, not even Management
  const ownStates = states.data?.filter((state) => state.stateHeadEmail === user.email)
  const rows = data?.filter(
    (district) => containsText(search, district.districtName, district.districtHeadEmail) && isInLocation({ stateId: district.state.stateId }, { stateId: choice.stateId }),
  )

  const columns: Column<DistrictResponse>[] = [
    { header: "District", cell: (district) => district.districtName },
    { header: "State", cell: (district) => district.state.stateName },
    { header: "Head", cell: (district) => <HeadCell email={district.districtHeadEmail} headRole="DISTRICT_HEAD" /> },
  ]
  if (ownStates?.length) {
    columns.push({
      header: "Actions",
      cell: (district) =>
        district.state.stateHeadEmail === user.email && (
          <Button size="sm" variant="outline" aria-label={`Change head of ${district.districtName}`} onClick={() => setChanging(district)}>Change head</Button>
        ),
    })
  }

  return (
    <>
      <FilterBar>
        <SearchInput label="Search district or head" onSearch={setSearch} />
        {seesStates && <LocationFilter value={choice} onChange={setChoice} levels={["state"]} />}
        {!!ownStates?.length && <Button className="sm:ml-auto" onClick={() => setIsAdding(true)}>Add district</Button>}
      </FilterBar>
      {ownStates?.length === 0 && <OnlyHeadsHint text="Only the head of a state can add districts to it or change their heads." />}
      <LocalTable
        key={search + choice.stateId} columns={columns} rows={rows} getRowId={(district) => district.districtId}
        error={error} onRetry={() => void refetch()} emptyTitle="No districts"
      />
      {isAdding && (
        <AddLocationDialog
          kind="district" parents={ownStates?.map((state) => ({ value: state.stateId, label: state.stateName }))} onClose={() => setIsAdding(false)}
        />
      )}
      {changing && (
        <ChangeHeadDialog kind="district" id={changing.districtId} name={changing.districtName} currentHead={changing.districtHeadEmail} onClose={() => setChanging(undefined)} />
      )}
    </>
  )
}
