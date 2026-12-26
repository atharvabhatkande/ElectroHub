import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { TextField } from "@/components/FormFields"
import { useSave } from "@/hooks/useSave"
import { mobileSchema, nameSchema, showFormError } from "@/lib/validation"
import type { CustomerDetailsResponse, CustomerUpdateRequest, SingleResponse } from "@/types/api"

const schema = z.object({ customerName: nameSchema, mobileNo: mobileSchema })

/** The backend can change only these two fields */
export function EditCustomerDialog({ customer, tenantId, onClose }: { customer: CustomerDetailsResponse; tenantId: string; onClose: () => void }) {
  const save = useSave(
    (request: CustomerUpdateRequest) => sendData<SingleResponse>("patch", `/platform/crm/customer/${customer.customerId}?tenantId=${tenantId}`, request),
    ["/platform/crm/customer"],
  )
  const { register, handleSubmit, setError, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { customerName: customer.customerName, mobileNo: customer.mobileNo },
  })
  const { errors, isSubmitting } = formState

  async function submit(form: CustomerUpdateRequest) {
    try {
      await save.mutateAsync(form)
      toast.success("The contact data was saved")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["customerName", "mobileNo"])
    }
  }

  return (
    <Modal title="Change contact data" description="The email and the address cannot be changed." isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Save" error={errors.root?.message}>
        <TextField label="Name" autoComplete="off" error={errors.customerName?.message} {...register("customerName")} />
        <TextField label="Mobile number" type="tel" autoComplete="off" error={errors.mobileNo?.message} {...register("mobileNo")} />
      </DialogForm>
    </Modal>
  )
}
