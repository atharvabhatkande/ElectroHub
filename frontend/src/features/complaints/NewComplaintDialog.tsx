import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { SelectField, TextAreaField } from "@/components/FormFields"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, longTextSchema, showFormError } from "@/lib/validation"
import type { ComplaintRequest, CustomerMeterResponse, SingleResponse } from "@/types/api"

const schema = z.object({ customerMeterId: choiceSchema, description: longTextSchema(1000) })

type NewComplaintDialogProps = { tenantId: string; meters: CustomerMeterResponse[]; onClose: () => void }

export function NewComplaintDialog({ tenantId, meters, onClose }: NewComplaintDialogProps) {
  const save = useSave(
    (request: ComplaintRequest) => sendData<SingleResponse>("post", `/platform/customer/complaints?tenantId=${tenantId}`, request),
    ["/platform/customer/complaints"],
  )
  const { register, handleSubmit, setError, formState } = useForm({
    resolver: zodResolver(schema),
    // Most customers have one meter, so it is already chosen
    defaultValues: { customerMeterId: meters.length === 1 ? String(meters[0].customerMeterId) : "", description: "" },
  })
  const { errors, isSubmitting } = formState

  async function submit({ customerMeterId, description }: z.infer<typeof schema>) {
    try {
      await save.mutateAsync({ customerMeterId: Number(customerMeterId), description })
      toast.success("Your complaint was sent to the provider")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["customerMeterId", "description"])
    }
  }

  return (
    <Modal title="Report a problem" description="The call centre of your provider sends a technician. You can follow every step here." isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Send complaint" error={errors.root?.message}>
        <SelectField label="Meter" error={errors.customerMeterId?.message} {...register("customerMeterId")}>
          <option value="">Please choose</option>
          {meters.map((meter) => <option key={meter.customerMeterId} value={meter.customerMeterId}>{meter.meterNo} ({meter.meterType}, {meter.customerArea})</option>)}
        </SelectField>
        <TextAreaField label="What is the problem?" hint="For example since when, and what you see on the meter. At most 1000 characters." error={errors.description?.message} {...register("description")} />
      </DialogForm>
    </Modal>
  )
}
