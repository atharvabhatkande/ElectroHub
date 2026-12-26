import { useState } from "react"
import { toast } from "sonner"
import { sendData, type Params } from "@/api/client"
import { useCurrentUser } from "@/auth/AuthContext"
import { getRoleLabel, isMoreSenior, MANAGEMENT_ROLES, PROVIDER_ADMIN_ROLES } from "@/auth/roles"
import { DataTable, type Column, type Sort } from "@/components/DataTable"
import { ConfirmDialog } from "@/components/Dialogs"
import { Pagination } from "@/components/Pagination"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { StaffDetailsDialog } from "@/features/staff/StaffDetailsDialog"
import { useApiQuery } from "@/hooks/useApiQuery"
import { useSave } from "@/hooks/useSave"
import type { AccountStatusRequest, Page, StaffResponse, TenantStaffResponse } from "@/types/api"

/** Both answers have the same fields. Only the possible roles are different. */
export type StaffMember = StaffResponse | TenantStaffResponse

/** The parameters of the request. The page with the filters keeps them in its state. */
export type StaffQuery = Params & Sort & { page: number }
export const FIRST_STAFF_QUERY: StaffQuery = { page: 0, size: 10, name: "id", sortDirection: "desc" }

type StaffTableProps = {
  url: "/platform/staff" | "/tenant/staff"
  query: StaffQuery
  onQueryChange: (query: StaffQuery) => void
}

/** Staff list for the service company and for providers: table, details, and disabling or enabling an account */
export function StaffTable({ url, query, onQueryChange }: StaffTableProps) {
  const user = useCurrentUser()
  const { data, error, refetch } = useApiQuery<Page<StaffMember>>(url, query)
  const [shownId, setShownId] = useState<number>()
  const [changing, setChanging] = useState<StaffMember>()
  const changeStatus = useSave(
    ({ staffId, enabled }: AccountStatusRequest & { staffId: number }) => sendData("patch", `${url}/${staffId}/status`, { enabled }),
    [url],
  )

  // The backend has the same rule: heads may look, but only administrators may change, and only people with a lower role
  const isAdministrator = MANAGEMENT_ROLES.includes(user.role) || PROVIDER_ADMIN_ROLES.includes(user.role)
  const mayChange = (person: StaffMember) => isAdministrator && isMoreSenior(user.role, person.role)

  async function confirmChange() {
    if (!changing) return
    await changeStatus.mutateAsync({ staffId: changing.staffId, enabled: !changing.enabled })
    toast.success(changing.enabled ? "The account is disabled" : "The account is enabled")
  }

  const columns: Column<StaffMember>[] = [
    { header: "Name", sortField: "fullName", cell: (person) => person.fullName ?? "Not entered yet" },
    { header: "Email", sortField: "username", cell: (person) => person.email },
    { header: "Role", cell: (person) => getRoleLabel(person.role) },
    { header: "Status", cell: (person) => <StatusBadge status={person.enabled ? "ENABLED" : "DISABLED"} /> },
    {
      header: "Actions",
      cell: (person) => (
        <span className="flex gap-2">
          <Button size="sm" variant="outline" aria-label={`Details of ${person.email}`} onClick={() => setShownId(person.staffId)}>Details</Button>
          {mayChange(person) && (
            <Button size="sm" variant="ghost" aria-label={`${person.enabled ? "Disable" : "Enable"} ${person.email}`} onClick={() => setChanging(person)}>
              {person.enabled ? "Disable" : "Enable"}
            </Button>
          )}
        </span>
      ),
    },
  ]

  return (
    <div className="space-y-3">
      <DataTable
        columns={columns} rows={data?.data} getRowId={(person) => person.staffId} error={error} onRetry={() => void refetch()}
        emptyTitle="No staff found" emptyText="Change the filters, or invite somebody."
        sort={query} onSortChange={(sort) => onQueryChange({ ...query, ...sort, page: 0 })}
      />
      {data && !error && <Pagination page={data} onPageChange={(page) => onQueryChange({ ...query, page })} />}

      {shownId !== undefined && <StaffDetailsDialog url={`${url}/${shownId}`} onClose={() => setShownId(undefined)} />}
      <ConfirmDialog
        title={changing?.enabled ? "Disable this account?" : "Enable this account?"}
        text={
          changing?.enabled
            ? `${changing.email} is logged out immediately and cannot log in any more. You can enable the account again.`
            : `${changing?.email} can log in again with the old password.`
        }
        confirmLabel={changing?.enabled ? "Disable account" : "Enable account"} isDestructive={changing?.enabled}
        isOpen={!!changing} onClose={() => setChanging(undefined)} onConfirm={confirmChange}
      />
    </div>
  )
}
