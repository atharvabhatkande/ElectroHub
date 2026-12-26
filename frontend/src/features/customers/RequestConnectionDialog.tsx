import { zodResolver } from "@hookform/resolvers/zod"
import { useForm, useWatch } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { Detail, Details } from "@/components/Details"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { OptionsField } from "@/components/FormFields"
import { getAddressText } from "@/features/customers/CustomerDetails"
import { useMeterOffers } from "@/features/customers/useMeterOffers"
import { useSave } from "@/hooks/useSave"
import { formatMoney, formatRate } from "@/lib/format"
import { choiceSchema, showFormError } from "@/lib/validation"
import type { CustomerAddressResponse, CustomerDetailsResponse, MeterConnectionRequest, SingleResponse } from "@/types/api"

const schema = z.object({ meterTypeId: choiceSchema })

type RequestConnectionDialogProps = { customer: CustomerDetailsResponse; address: CustomerAddressResponse; tenantId: string; onClose: () => void }

/** Asks for a meter at an address. Afterwards the city head sends a technician. */
export function RequestConnectionDialog({ customer, address, tenantId, onClose }: RequestConnectionDialogProps) {
  const offers = useMeterOffers(tenantId)
  const save = useSave((request: MeterConnectionRequest) => sendData<SingleResponse>("post", "/platform/crm/meter-connection", request), ["/platform/crm/customer"])
  const { register, handleSubmit, setError, control, formState } = useForm({ resolver: zodResolver(schema), defaultValues: { meterTypeId: "" } })
  const { errors, isSubmitting } = formState
  const meterTypeId = useWatch({ control, name: "meterTypeId" })
  const chosen = offers.data?.find((offer) => String(offer.meterTypeId) === meterTypeId)

  async function submit(form: z.infer<typeof schema>) {
    try {
      await save.mutateAsync({ tenantId, customerEmail: customer.customerEmail, addressId: address.addressId, meterTypeId: Number(form.meterTypeId) })
      toast.success("The meter was requested")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["meterTypeId"], { 409: "A meter was already requested for this address." })
    }
  }

  return (
    <Modal title="Request a meter" description={getAddressText(address)} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Request meter" error={errors.root?.message}>
        <OptionsField
          label="Meter type" error={errors.meterTypeId?.message} loadError={offers.error} emptyText="This provider has no meter types yet."
          options={offers.data?.map((offer) => ({ value: offer.meterTypeId, label: offer.meterName }))} {...register("meterTypeId")}
        />
        {chosen && (
          <div className="bg-muted rounded-md border p-4">
            <Details>
              <Detail label="Rate">{formatRate(chosen.ratePerUnit)}</Detail>
              <Detail label="Fixed charge per bill">{formatMoney(chosen.fixedCharge)}</Detail>
              <Detail label="Description">{chosen.description}</Detail>
            </Details>
          </div>
        )}
        <p className="text-muted-foreground text-sm">Compare the rates with the customer first. A request cannot be changed or cancelled.</p>
      </DialogForm>
    </Modal>
  )
}
