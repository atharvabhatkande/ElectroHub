import { useState } from "react"
import { CALL_CENTRE_ROLES, getRoleLabel } from "@/auth/roles"
import type { Column } from "@/components/DataTable"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { AssignAreasDialog } from "@/features/callCentres/AssignAreasDialog"
import { useAllPages, useApiQuery } from "@/hooks/useApiQuery"
import { containsText } from "@/lib/format"
import type { BpoResponse, BpoStaffResponse, TenantLocationResponse, TenantStaffResponse } from "@/types/api"

export type StaffWithAreas = { person: TenantStaffResponse; areas: TenantLocationResponse[] }

/** Who works in this call centre, and for which areas */
export function CallCentreStaff({ centre, onBack }: { centre: BpoResponse; onBack: () => void }) {
  const staff = useAllPages<TenantStaffResponse>("/tenant/staff", { name: "fullName", sortDirection: "asc" })
  const assigned = useApiQuery<BpoStaffResponse[]>(`/tenant/bpo/${centre.bpoId}/staff`)
  const [search, setSearch] = useState("")
  const [show, setShow] = useState("")
  const [changing, setChanging] = useState<StaffWithAreas>()

  // The backend lists only people with areas. The others come from the staff list, so somebody new can get areas here.
  const people =
    staff.data &&
    assigned.data &&
    staff.data
      .filter((person) => CALL_CENTRE_ROLES.includes(person.role))
      .map((person): StaffWithAreas => ({ person, areas: assigned.data.find((entry) => entry.staff.staffId === person.staffId)?.areas ?? [] }))
      .filter(({ person, areas }) => person.enabled || areas.length > 0)
  const rows = people?.filter(
    ({ person, areas }) => containsText(search, person.fullName, person.email, ...areas.map((area) => area.areaName)) && (!show || (show === "with") === areas.length > 0),
  )

  const columns: Column<StaffWithAreas>[] = [
    { header: "Name", cell: ({ person }) => person.fullName ?? person.email },
    { header: "Role", cell: ({ person }) => getRoleLabel(person.role) },
    { header: "Account", cell: ({ person }) => <StatusBadge status={person.enabled ? "ENABLED" : "DISABLED"} /> },
    {
      header: "Areas", className: "min-w-48 whitespace-normal",
      cell: ({ areas }) => (areas.length ? areas.map((area) => `${area.areaName} (${area.cityName})`).join(", ") : <span className="text-muted-foreground">None, sees no complaints</span>),
    },
    {
      header: "Actions",
      cell: (row) => <Button size="sm" variant="outline" aria-label={`Choose areas of ${row.person.email}`} onClick={() => setChanging(row)}>Choose areas</Button>,
    },
  ]

  return (
    <>
      <PageHeader title={centre.bpoName} description={`Call centre for ${centre.stateName}`} actions={<Button variant="outline" onClick={onBack}>All call centres</Button>} />
      {!centre.active && <div className="mb-4"><Message type="info">This call centre is inactive. Its staff see no complaints.</Message></div>}
      <FilterBar>
        <SearchInput label="Search person or area" onSearch={setSearch} />
        <FilterSelect label="Areas" value={show} onChange={setShow} options={[{ value: "with", label: "Assigned" }, { value: "without", label: "Not assigned" }]} />
      </FilterBar>
      <LocalTable
        key={search + show} columns={columns} rows={rows} getRowId={({ person }) => person.staffId} error={staff.error ?? assigned.error}
        onRetry={() => { void staff.refetch(); void assigned.refetch() }} emptyTitle="No call centre staff"
        emptyText="Invite personnel, managers or higher managers. They cannot open complaints until you assign areas to them here."
      />
      {changing && <AssignAreasDialog centre={centre} staff={changing} onClose={() => setChanging(undefined)} />}
    </>
  )
}
