import { useState } from "react"
import { getRoleLabel, PROVIDER_ROLES } from "@/auth/roles"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { PageHeader } from "@/components/PageHeader"
import { InviteButton } from "@/features/invitations/InviteButton"
import { FIRST_STAFF_QUERY, StaffTable, type StaffQuery } from "@/features/staff/StaffTable"

/** Staff of the own provider. No provider is sent: the backend takes it from the token. */
export default function TenantStaffPage() {
  const [query, setQuery] = useState<StaffQuery>(FIRST_STAFF_QUERY)
  // The search answers later, so it must change the newest state and not the one from the time of typing
  const setFilter = (filter: Partial<StaffQuery>) => setQuery((current) => ({ ...current, ...filter, page: 0 }))

  return (
    <>
      <PageHeader title="Staff" description="People of your organisation" actions={<InviteButton />} />
      <FilterBar>
        <SearchInput label="Search name or email" onSearch={(search) => setFilter({ search: search || undefined })} />
        <FilterSelect
          label="Role" value={String(query.role ?? "")} options={PROVIDER_ROLES.map((role) => ({ value: role, label: getRoleLabel(role) }))}
          onChange={(role) => setFilter({ role: role || undefined })}
        />
        <FilterSelect
          label="Status" value={String(query.enabled ?? "")} options={[{ value: "true", label: "Enabled" }, { value: "false", label: "Disabled" }]}
          onChange={(enabled) => setFilter({ enabled: enabled || undefined })}
        />
      </FilterBar>
      <StaffTable url="/tenant/staff" query={query} onQueryChange={setQuery} />
    </>
  )
}
