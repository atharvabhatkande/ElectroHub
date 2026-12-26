import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { OptionsField, TextField } from "@/components/FormFields"
import { toProviderOptions, useProviders } from "@/features/providers/useProviders"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, showFormError } from "@/lib/validation"
import type { GenerateBillRequest, SingleResponse } from "@/types/api"

/** Today as "2026-12-26" in the time zone of the user */
function getToday() {
  const now = new Date()
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`
}

const schema = z.object({
  tenantId: choiceSchema,
  amount: z.string().trim()
    .regex(/^\d{1,12}(\.\d{1,2})?$/, "Enter an amount such as 1500 or 1500.50")
    .refine((amount) => Number(amount) > 0, "Must be more than 0"),
  dueDate: z.string().min(1, "Choose a date").refine((date) => date > getToday(), "Must be after today"),
})
type InvoiceForm = z.infer<typeof schema>

export function AddInvoiceDialog({ onClose }: { onClose: () => void }) {
  const providers = useProviders()
  const save = useSave((request: GenerateBillRequest) => sendData<SingleResponse>("post", "/platform/tenant-billing", request), ["/platform/tenant-billing"])
  const { register, handleSubmit, setError, formState } = useForm<InvoiceForm>({
    resolver: zodResolver(schema),
    defaultValues: { tenantId: "", amount: "", dueDate: "" },
  })
  const { errors, isSubmitting } = formState

  async function submit({ tenantId, amount, dueDate }: InvoiceForm) {
    try {
      // The backend wants a date with a time
      await save.mutateAsync({ tenantId, amount: Number(amount), dueDate: `${dueDate}T00:00:00` })
      toast.success("The invoice was created")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["tenantId", "amount", "dueDate"])
    }
  }

  return (
    <Modal title="Create an invoice" description="The amount cannot be changed afterwards. No email is sent." isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Create invoice" error={errors.root?.message}>
        <OptionsField
          label="Provider" error={errors.tenantId?.message} loadError={providers.error} emptyText="Add a provider first."
          options={toProviderOptions(providers.data)} {...register("tenantId")}
        />
        <TextField label="Amount in rupees" inputMode="decimal" autoComplete="off" error={errors.amount?.message} {...register("amount")} />
        <TextField label="Due date" type="date" error={errors.dueDate?.message} {...register("dueDate")} />
      </DialogForm>
    </Modal>
  )
}
