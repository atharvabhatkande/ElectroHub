import { useState } from "react"
import { useCurrentUser } from "@/auth/AuthContext"
import { MANAGEMENT_ROLES } from "@/auth/roles"
import type { Column } from "@/components/DataTable"
import { FilterBar, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { Button } from "@/components/ui/button"
import { AddLocationDialog } from "@/features/locations/AddLocationDialog"
import { ChangeHeadDialog } from "@/features/locations/ChangeHeadDialog"
import { HeadCell } from "@/features/locations/HeadCell"
import { useStates } from "@/features/locations/useLocations"
import { containsText } from "@/lib/format"
import type { StateResponse } from "@/types/api"

export function StatesTab() {
  const user = useCurrentUser()
  const isManagement = MANAGEMENT_ROLES.includes(user.role)
  const { data, error, refetch } = useStates()
  const [search, setSearch] = useState("")
  const [isAdding, setIsAdding] = useState(false)
  const [changing, setChanging] = useState<StateResponse>()

  const columns: Column<StateResponse>[] = [
    { header: "State", cell: (state) => state.stateName },
    { header: "Head", cell: (state) => <HeadCell email={state.stateHeadEmail} headRole="STATE_HEAD" /> },
  ]
  if (isManagement) {
    columns.push({
      header: "Actions",
      cell: (state) => <Button size="sm" variant="outline" aria-label={`Change head of ${state.stateName}`} onClick={() => setChanging(state)}>Change head</Button>,
    })
  }

  return (
    <>
      <FilterBar>
        <SearchInput label="Search state or head" onSearch={setSearch} />
        {isManagement && <Button className="sm:ml-auto" onClick={() => setIsAdding(true)}>Add state</Button>}
      </FilterBar>
      <LocalTable
        key={search} columns={columns} rows={data?.filter((state) => containsText(search, state.stateName, state.stateHeadEmail))}
        getRowId={(state) => state.stateId} error={error} onRetry={() => void refetch()} emptyTitle="No states"
      />
      {isAdding && <AddLocationDialog kind="state" onClose={() => setIsAdding(false)} />}
      {changing && (
        <ChangeHeadDialog kind="state" id={changing.stateId} name={changing.stateName} currentHead={changing.stateHeadEmail} onClose={() => setChanging(undefined)} />
      )}
    </>
  )
}
