import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { SelectField } from "@/components/FormFields"
import { useSave } from "@/hooks/useSave"
import { formatMoney } from "@/lib/format"
import { showFormError } from "@/lib/validation"
import type { Invoice } from "@/features/invoices/invoices"
import type { SingleResponse, TenantBillingStatusUpdateRequest } from "@/types/api"

/** The status is a note of Management. The application does not receive payments. */
export function InvoiceStatusDialog({ invoice, onClose }: { invoice: Invoice; onClose: () => void }) {
  const save = useSave(
    (request: TenantBillingStatusUpdateRequest) => sendData<SingleResponse>("patch", `/platform/tenant-billing/status/${invoice.tenantBillingId}`, request),
    ["/platform/tenant-billing"],
  )
  const { register, handleSubmit, setError, formState } = useForm<TenantBillingStatusUpdateRequest>({ defaultValues: { billingStatus: invoice.billingStatus } })

  async function submit(form: TenantBillingStatusUpdateRequest) {
    try {
      await save.mutateAsync(form)
      toast.success("The status was saved")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["billingStatus"])
    }
  }

  return (
    <Modal title={`Invoice ${invoice.tenantBillingId}`} description={`${invoice.providerName}, ${formatMoney(invoice.amount)}`} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={formState.isSubmitting} submitLabel="Save status" error={formState.errors.root?.message}>
        <SelectField label="Status" {...register("billingStatus")}>
          <option value="PENDING">Pending</option>
          <option value="DUE">Due</option>
          <option value="PAID">Paid</option>
        </SelectField>
      </DialogForm>
    </Modal>
  )
}
