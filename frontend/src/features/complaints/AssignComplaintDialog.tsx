import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { OptionsField } from "@/components/FormFields"
import { isWorkOpen } from "@/features/complaints/complaintRules"
import { useApiQuery } from "@/hooks/useApiQuery"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, showFormError } from "@/lib/validation"
import type { ComplaintAssignRequest, ComplaintResponse, SingleResponse, TechnicianResponse } from "@/types/api"

const schema = z.object({ technicianId: choiceSchema })

/** Sends a technician, or another one instead. The backend uses the same address for both. */
export function AssignComplaintDialog({ complaint, onClose }: { complaint: ComplaintResponse; onClose: () => void }) {
  const url = `/tenant/complaint/${complaint.complaintId}`
  const technicians = useApiQuery<TechnicianResponse[]>(`${url}/technicians`)
  const save = useSave((request: ComplaintAssignRequest) => sendData<SingleResponse>("post", `${url}/assign`, request), ["/tenant/complaint"])
  const { register, handleSubmit, setError, formState } = useForm({ resolver: zodResolver(schema), defaultValues: { technicianId: "" } })
  const { errors, isSubmitting } = formState
  const isReplacing = isWorkOpen(complaint.status)
  // After a finished visit the same person may go again, but not while the work is still open
  const available = technicians.data?.filter((person) => !isReplacing || person.technicianId !== complaint.technicianId)

  async function submit({ technicianId }: z.infer<typeof schema>) {
    try {
      await save.mutateAsync({ technicianId: Number(technicianId) })
      toast.success("The technician was assigned")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["technicianId"])
    }
  }

  return (
    <Modal
      title={isReplacing ? "Change the technician" : "Send a technician"} isOpen onClose={onClose}
      description={isReplacing ? `${complaint.technicianName ?? "The present technician"} loses this job. The history keeps the name.` : `To ${complaint.customerName} in ${complaint.area}`}
    >
      <DialogForm
        onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} error={errors.root?.message}
        submitLabel={isReplacing ? "Change technician" : "Send technician"}
      >
        <OptionsField
          label="Technician" error={errors.technicianId?.message} loadError={technicians.error} {...register("technicianId")}
          options={available?.map((person) => ({ value: person.technicianId, label: `${person.fullName ?? "Without name"} (${person.email})` }))}
          emptyText={`No ${isReplacing ? "other " : ""}active technician works in ${complaint.area}. The service company assigns technicians to areas.`}
        />
      </DialogForm>
    </Modal>
  )
}
