import { toast } from "sonner"
import { sendData } from "@/api/client"
import { NoteDialog } from "@/features/complaints/NoteDialog"
import { useSave } from "@/hooks/useSave"
import type { ComplaintResolveRequest, SingleResponse } from "@/types/api"

/** Closes a fixed complaint. The customer can read the note. */
export function ResolveComplaintDialog({ complaintId, onClose }: { complaintId: number; onClose: () => void }) {
  const save = useSave(
    (request: ComplaintResolveRequest) => sendData<SingleResponse>("patch", `/tenant/complaint/${complaintId}/resolve`, request),
    ["/tenant/complaint"],
  )
  return (
    <NoteDialog
      title="Resolve this complaint?" description="First ask the customer if the problem is really gone. A closed complaint cannot be opened again."
      label="Closing note" hint="The customer can read this note." submitLabel="Resolve" onClose={onClose}
      onSave={async (resolutionNote) => {
        await save.mutateAsync({ resolutionNote })
        toast.success("The complaint is closed")
      }}
    />
  )
}
