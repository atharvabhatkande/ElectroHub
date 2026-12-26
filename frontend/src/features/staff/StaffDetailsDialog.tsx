import { getRoleLabel } from "@/auth/roles"
import { Detail, Details } from "@/components/Details"
import { Modal } from "@/components/Dialogs"
import { ErrorState } from "@/components/States"
import { StatusBadge } from "@/components/StatusBadge"
import { Skeleton } from "@/components/ui/skeleton"
import { useApiQuery } from "@/hooks/useApiQuery"
import { getLocationText } from "@/lib/format"
import type { StaffDetailsResponse, TenantStaffResponse } from "@/types/api"

/** Only the service company sends locations. For provider staff they are part of the call centres. */
export function StaffDetailsDialog({ url, onClose }: { url: string; onClose: () => void }) {
  const { data: person, error, refetch } = useApiQuery<StaffDetailsResponse | TenantStaffResponse>(url)
  return (
    <Modal title="Staff details" isOpen onClose={onClose}>
      {error ? (
        <ErrorState error={error} onRetry={() => void refetch()} />
      ) : !person ? (
        <Skeleton className="h-28" />
      ) : (
        <Details>
          <Detail label="Name">{person.fullName ?? "Not entered yet"}</Detail>
          <Detail label="Email">{person.email}</Detail>
          <Detail label="Role">{getRoleLabel(person.role)}</Detail>
          <Detail label="Status"><StatusBadge status={person.enabled ? "ENABLED" : "DISABLED"} /></Detail>
          {"locations" in person && (
            <Detail label="Locations">{person.locations.map(getLocationText).join(", ") || "None"}</Detail>
          )}
        </Details>
      )}
    </Modal>
  )
}
