import { useState } from "react"
import { useSearchParams } from "react-router"
import { toast } from "sonner"
import { sendData } from "@/api/client"
import type { Column } from "@/components/DataTable"
import { ConfirmDialog } from "@/components/Dialogs"
import { LocalTable } from "@/components/LocalTable"
import { PageHeader } from "@/components/PageHeader"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { CallCentreDialog } from "@/features/callCentres/CallCentreDialog"
import { CallCentreStaff } from "@/features/callCentres/CallCentreStaff"
import { useAllPages } from "@/hooks/useApiQuery"
import { useSave } from "@/hooks/useSave"
import type { BpoResponse } from "@/types/api"

/** One call centre per state ("BPO" in the backend). The address ?centre=3 shows the staff of a call centre. */
export default function CallCentresPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const { data, error, refetch } = useAllPages<BpoResponse>("/tenant/bpo")
  const [isAdding, setIsAdding] = useState(false)
  const [renaming, setRenaming] = useState<BpoResponse>()
  const [changing, setChanging] = useState<BpoResponse>()
  const changeStatus = useSave((centre: BpoResponse) => sendData<BpoResponse>("patch", `/tenant/bpo/${centre.bpoId}`, { active: !centre.active }), ["/tenant/bpo"])

  const openCentre = data?.find((centre) => String(centre.bpoId) === searchParams.get("centre"))
  if (openCentre) return <CallCentreStaff centre={openCentre} onBack={() => setSearchParams({})} />

  const columns: Column<BpoResponse>[] = [
    { header: "Name", cell: (centre) => centre.bpoName },
    { header: "State", cell: (centre) => centre.stateName },
    { header: "Status", cell: (centre) => <StatusBadge status={centre.active ? "ACTIVE" : "INACTIVE"} /> },
    {
      header: "Actions",
      cell: (centre) => (
        <span className="flex gap-2">
          <Button size="sm" variant="outline" aria-label={`Staff and areas of ${centre.bpoName}`} onClick={() => setSearchParams({ centre: String(centre.bpoId) })}>Staff and areas</Button>
          <Button size="sm" variant="ghost" aria-label={`Rename ${centre.bpoName}`} onClick={() => setRenaming(centre)}>Rename</Button>
          <Button size="sm" variant="ghost" aria-label={`${centre.active ? "Deactivate" : "Activate"} ${centre.bpoName}`} onClick={() => setChanging(centre)}>
            {centre.active ? "Deactivate" : "Activate"}
          </Button>
        </span>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        title="Call centres" description="One call centre per state. Its staff handle the complaints of their areas."
        actions={<Button onClick={() => setIsAdding(true)}>Add call centre</Button>}
      />
      <LocalTable
        columns={columns} rows={data} getRowId={(centre) => centre.bpoId} error={error} onRetry={() => void refetch()} emptyTitle="No call centres"
        emptyText="Personnel and managers see no complaints until a call centre exists and areas are assigned to them."
      />
      {isAdding && <CallCentreDialog centres={data ?? []} onClose={() => setIsAdding(false)} />}
      {renaming && <CallCentreDialog centre={renaming} centres={data ?? []} onClose={() => setRenaming(undefined)} />}
      <ConfirmDialog
        title={`${changing?.active ? "Deactivate" : "Activate"} ${changing?.bpoName}?`} isDestructive={changing?.active}
        text={changing?.active ? "Its staff see no complaints until you activate it again. The assigned areas are kept." : "Its staff see the complaints of their areas again."}
        confirmLabel={changing?.active ? "Deactivate" : "Activate"} isOpen={!!changing} onClose={() => setChanging(undefined)}
        onConfirm={async () => {
          if (!changing) return
          await changeStatus.mutateAsync(changing)
          toast.success(`${changing.bpoName} is ${changing.active ? "inactive" : "active"}`)
        }}
      />
    </>
  )
}
