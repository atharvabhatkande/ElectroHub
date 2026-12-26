import { useState } from "react"
import { useCurrentUser } from "@/auth/AuthContext"
import { getRoleLabel, MANAGEMENT_ROLES } from "@/auth/roles"
import type { Column } from "@/components/DataTable"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { PageHeader } from "@/components/PageHeader"
import { StatusBadge } from "@/components/StatusBadge"
import { InviteButton } from "@/features/invitations/InviteButton"
import { useProviders } from "@/features/providers/useProviders"
import { useAllPages } from "@/hooks/useApiQuery"
import { containsText, formatDateTime, getLocationText } from "@/lib/format"
import type { InvitationDetailsResponse, TenantInvitationDetailsResponse } from "@/types/api"

type Invitation = TenantInvitationDetailsResponse | InvitationDetailsResponse

/** Open and expired invitations, for both sides. An accepted invitation disappears: the person is then in the staff list. */
export default function InvitationsPage() {
  const user = useCurrentUser()
  const isManagement = MANAGEMENT_ROLES.includes(user.role)
  const { data, error, refetch } = useAllPages<Invitation>(`/${user.kind}/invite`, { name: "id", sortDirection: "desc" })
  const providers = useProviders(isManagement || user.role === "SALES")
  const [search, setSearch] = useState("")
  const [status, setStatus] = useState("")
  const rows = data?.filter((invitation) => containsText(search, invitation.email) && (!status || invitation.status === status))

  function getPlace(invitation: Invitation) {
    if (!("location" in invitation)) return ""
    if (invitation.location) return getLocationText(invitation.location)
    return providers.data?.find((provider) => provider.tenantId === invitation.tenantId)?.providerName ?? ""
  }

  const columns: Column<Invitation>[] = [
    { header: "Email", cell: (invitation) => invitation.email },
    { header: "Role", cell: (invitation) => getRoleLabel(invitation.role) },
    ...(user.kind === "platform" ? [{ header: "For", cell: getPlace }] : []),
    { header: "Status", cell: (invitation) => <StatusBadge status={invitation.status} /> },
    { header: "Valid until", cell: (invitation) => formatDateTime(invitation.expireAt) },
    { header: "Invited by", cell: (invitation) => invitation.invitedBy },
  ]

  return (
    <>
      <PageHeader
        title="Invitations" actions={<InviteButton />}
        description={user.kind === "tenant" || isManagement ? "All invitations that were not accepted yet" : "Your invitations that were not accepted yet"}
      />
      <FilterBar>
        <SearchInput label="Search email" onSearch={setSearch} />
        <FilterSelect
          label="Status" value={status} onChange={setStatus}
          options={[{ value: "PENDING", label: "Pending" }, { value: "EXPIRED", label: "Expired" }]}
        />
      </FilterBar>
      <LocalTable
        key={search + status} columns={columns} rows={rows} getRowId={(invitation) => invitation.invitationId}
        error={error} onRetry={() => void refetch()} emptyTitle="No invitations"
        emptyText="Accepted invitations are not listed. The people are in the staff list."
      />
    </>
  )
}
