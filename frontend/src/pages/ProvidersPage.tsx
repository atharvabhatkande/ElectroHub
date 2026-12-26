import { useState } from "react"
import { toast } from "sonner"
import { sendData } from "@/api/client"
import type { Column } from "@/components/DataTable"
import { ConfirmDialog } from "@/components/Dialogs"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { PageHeader } from "@/components/PageHeader"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { InviteDialog } from "@/features/invitations/InviteDialog"
import { AddProviderDialog } from "@/features/providers/AddProviderDialog"
import { ProviderDetailsDialog } from "@/features/providers/ProviderDetailsDialog"
import { RenameProviderDialog } from "@/features/providers/RenameProviderDialog"
import { PROVIDER_URLS, useProviders } from "@/features/providers/useProviders"
import { useSave } from "@/hooks/useSave"
import { containsText } from "@/lib/format"
import type { TenantResponse, UpdateResponse } from "@/types/api"

type OpenDialog = { name: "add" } | { name: "details" | "rename" | "invite" | "status"; provider: TenantResponse }

/** Electricity providers (tenants). Sales see only the providers that they added or look after. */
export default function ProvidersPage() {
  const { data, error, refetch } = useProviders()
  const [search, setSearch] = useState("")
  const [status, setStatus] = useState("")
  const [dialog, setDialog] = useState<OpenDialog>()
  const close = () => setDialog(undefined)
  const changeStatus = useSave(
    (provider: TenantResponse) => sendData<UpdateResponse>("patch", `/platform/tenant/${provider.tenantId}`, { isActive: !provider.active }),
    PROVIDER_URLS,
  )

  const rows = data?.filter((provider) => containsText(search, provider.providerName) && (!status || String(provider.active) === status))

  const columns: Column<TenantResponse>[] = [
    { header: "Provider", cell: (provider) => provider.providerName },
    { header: "Status", cell: (provider) => <StatusBadge status={provider.active ? "ACTIVE" : "INACTIVE"} /> },
    { header: "Added by", cell: (provider) => provider.invitedBy ?? "Unknown" },
    {
      header: "Actions",
      cell: (provider) => (
        <span className="flex gap-2">
          <Button size="sm" variant="outline" aria-label={`Details of ${provider.providerName}`} onClick={() => setDialog({ name: "details", provider })}>Details</Button>
          {provider.active && (
            <Button size="sm" variant="ghost" aria-label={`Invite contact person of ${provider.providerName}`} onClick={() => setDialog({ name: "invite", provider })}>Invite contact</Button>
          )}
          <Button size="sm" variant="ghost" aria-label={`Rename ${provider.providerName}`} onClick={() => setDialog({ name: "rename", provider })}>Rename</Button>
          <Button size="sm" variant="ghost" aria-label={`${provider.active ? "Deactivate" : "Activate"} ${provider.providerName}`} onClick={() => setDialog({ name: "status", provider })}>
            {provider.active ? "Deactivate" : "Activate"}
          </Button>
        </span>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        title="Providers" description="Electricity providers that work with the service company"
        actions={<Button onClick={() => setDialog({ name: "add" })}>Add provider</Button>}
      />
      <FilterBar>
        <SearchInput label="Search provider" onSearch={setSearch} />
        <FilterSelect label="Status" value={status} onChange={setStatus} options={[{ value: "true", label: "Active" }, { value: "false", label: "Inactive" }]} />
      </FilterBar>
      <LocalTable
        key={search + status} columns={columns} rows={rows} getRowId={(provider) => provider.tenantId}
        error={error} onRetry={() => void refetch()} emptyTitle="No providers"
      />
      {dialog?.name === "add" && <AddProviderDialog onClose={close} />}
      {dialog?.name === "details" && <ProviderDetailsDialog tenantId={dialog.provider.tenantId} onClose={close} />}
      {dialog?.name === "rename" && <RenameProviderDialog provider={dialog.provider} onClose={close} />}
      {dialog?.name === "invite" && <InviteDialog onlyRole="POC" providerId={dialog.provider.tenantId} onClose={close} />}
      {dialog?.name === "status" && (
        <ConfirmDialog
          isOpen onClose={close} isDestructive={dialog.provider.active}
          title={`${dialog.provider.active ? "Deactivate" : "Activate"} ${dialog.provider.providerName}?`}
          text={dialog.provider.active ? "Nobody of this provider can log in or work until you activate it again. No data is deleted." : "The staff of this provider can log in again."}
          confirmLabel={dialog.provider.active ? "Deactivate" : "Activate"}
          onConfirm={async () => {
            await changeStatus.mutateAsync(dialog.provider)
            toast.success(`${dialog.provider.providerName} is ${dialog.provider.active ? "inactive" : "active"}`)
          }}
        />
      )}
    </>
  )
}
