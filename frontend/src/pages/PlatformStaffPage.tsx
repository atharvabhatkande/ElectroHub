import { useState } from "react"
import { useCurrentUser } from "@/auth/AuthContext"
import { getRoleLabel, isMoreSenior, PLATFORM_ROLES } from "@/auth/roles"
import { FilterBar, FilterSelect } from "@/components/Filters"
import { PageHeader } from "@/components/PageHeader"
import { InviteButton } from "@/features/invitations/InviteButton"
import { LocationFilter, type LocationChoice } from "@/features/locations/LocationFilter"
import { FIRST_STAFF_QUERY, StaffTable, type StaffQuery } from "@/features/staff/StaffTable"

/** Staff of the service company. Management sees everybody, a head only the own people: the backend decides. */
export default function PlatformStaffPage() {
  const user = useCurrentUser()
  const [query, setQuery] = useState<StaffQuery>(FIRST_STAFF_QUERY)
  const roles = PLATFORM_ROLES.filter((role) => role !== "CUSTOMER" && (role === user.role || isMoreSenior(user.role, role)))

  return (
    <>
      <PageHeader title="Staff" description="People of the service company" actions={<InviteButton />} />
      <FilterBar>
        <FilterSelect
          label="Role" value={String(query.role ?? "")} options={roles.map((role) => ({ value: role, label: getRoleLabel(role) }))}
          onChange={(role) => setQuery({ ...query, role: role || undefined, page: 0 })}
        />
        <LocationFilter value={query as LocationChoice} onChange={(choice) => setQuery({ ...query, ...choice, page: 0 })} />
      </FilterBar>
      <StaffTable url="/platform/staff" query={query} onQueryChange={setQuery} />
    </>
  )
}
