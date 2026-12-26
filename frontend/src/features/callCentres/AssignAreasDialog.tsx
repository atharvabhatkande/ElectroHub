import { useState, type FormEvent } from "react"
import { toast } from "sonner"
import { getErrorMessage } from "@/api/apiError"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { ErrorState } from "@/components/States"
import { Input } from "@/components/ui/input"
import { Skeleton } from "@/components/ui/skeleton"
import type { StaffWithAreas } from "@/features/callCentres/CallCentreStaff"
import { useTenantAreas } from "@/features/tenantLocations/useTenantLocations"
import { useSave } from "@/hooks/useSave"
import { containsText } from "@/lib/format"
import type { BpoResponse, BpoStaffRequest, SingleResponse } from "@/types/api"

type AssignAreasDialogProps = { centre: BpoResponse; staff: StaffWithAreas; onClose: () => void }

/** The request contains all areas of the person, not only the new ones: the backend replaces the old list */
export function AssignAreasDialog({ centre, staff, onClose }: AssignAreasDialogProps) {
  const { person } = staff
  const { data, error: loadError, refetch } = useTenantAreas()
  const [chosenIds, setChosenIds] = useState(staff.areas.map((area) => area.areaId))
  const [search, setSearch] = useState("")
  const [error, setError] = useState<string>()
  const save = useSave(
    (request: BpoStaffRequest) => sendData<SingleResponse>("put", `/tenant/bpo/${centre.bpoId}/staff/${person.staffId}`, request),
    ["/tenant/bpo"],
  )
  // A call centre works only for its own state
  const areas = data?.flatMap(({ stateId, areaId, areaName, cityName }) => (stateId === centre.stateId && areaId ? [{ areaId, areaName, cityName }] : []))
  const visibleAreas = areas?.filter((area) => containsText(search, area.areaName, area.cityName))

  function toggle(areaId: number) {
    setChosenIds(chosenIds.includes(areaId) ? chosenIds.filter((id) => id !== areaId) : [...chosenIds, areaId])
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(undefined)
    try {
      await save.mutateAsync({ areaIds: chosenIds })
      toast.success("The areas were saved")
      onClose()
    } catch (e) {
      setError(getErrorMessage(e))
    }
  }

  return (
    <Modal title={`Areas of ${person.fullName ?? person.email}`} description={`Areas in ${centre.stateName}. Without an area this person sees no complaints.`} isOpen onClose={onClose}>
      {loadError ? (
        <ErrorState error={loadError} onRetry={() => void refetch()} />
      ) : !visibleAreas ? (
        <Skeleton className="h-40" />
      ) : (
        <DialogForm onSubmit={submit} onCancel={onClose} isSubmitting={save.isPending} submitLabel="Save areas" error={error}>
          <Input
            type="search" aria-label="Search area or city" placeholder="Search area or city" value={search} onChange={(event) => setSearch(event.target.value)}
            onKeyDown={(event) => event.key === "Enter" && event.preventDefault()} // Enter must not save the form
          />
          <fieldset className="max-h-64 space-y-1 overflow-y-auto rounded-md border p-2">
            <legend className="sr-only">Areas</legend>
            {visibleAreas.map(({ areaId, areaName, cityName }) => (
              <label key={areaId} className="hover:bg-muted flex cursor-pointer items-center gap-3 rounded-sm px-2 py-1.5 text-sm">
                <input type="checkbox" className="accent-primary size-4" checked={chosenIds.includes(areaId)} onChange={() => toggle(areaId)} />
                {areaName} ({cityName})
              </label>
            ))}
            {visibleAreas.length === 0 && <p className="text-muted-foreground p-2 text-sm">{search ? "No area found." : `Add areas in ${centre.stateName} on the locations page first.`}</p>}
          </fieldset>
          <p className="text-muted-foreground text-sm">{chosenIds.length} chosen</p>
        </DialogForm>
      )}
    </Modal>
  )
}
