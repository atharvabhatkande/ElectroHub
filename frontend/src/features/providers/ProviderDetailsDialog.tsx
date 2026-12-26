import { Detail, Details } from "@/components/Details"
import { Modal } from "@/components/Dialogs"
import { ErrorState } from "@/components/States"
import { StatusBadge } from "@/components/StatusBadge"
import { Skeleton } from "@/components/ui/skeleton"
import { useApiQuery } from "@/hooks/useApiQuery"
import type { TenantResponse } from "@/types/api"

/** The answer also contains the schema name of the database. It is internal, so it is not shown. */
export function ProviderDetailsDialog({ tenantId, onClose }: { tenantId: string; onClose: () => void }) {
  const { data: provider, error, refetch } = useApiQuery<TenantResponse>(`/platform/tenant/${tenantId}`)
  return (
    <Modal title="Provider details" isOpen onClose={onClose}>
      {error ? (
        <ErrorState error={error} onRetry={() => void refetch()} />
      ) : !provider ? (
        <Skeleton className="h-28" />
      ) : (
        <>
          <Details>
            <Detail label="Name">{provider.providerName}</Detail>
            <Detail label="Status"><StatusBadge status={provider.active ? "ACTIVE" : "INACTIVE"} /></Detail>
            <Detail label="Added by">{provider.invitedBy ?? "Unknown"}</Detail>
            <Detail label="Organisation ID">{provider.tenantId}</Detail>
          </Details>
          <p className="text-muted-foreground text-sm">The staff of the provider need the organisation ID to log in. It is also in their invitation email.</p>
        </>
      )}
    </Modal>
  )
}
