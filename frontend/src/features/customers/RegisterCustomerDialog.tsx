import { zodResolver } from "@hookform/resolvers/zod"
import { useForm, useWatch } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { TextField } from "@/components/FormFields"
import { PlaceFields } from "@/features/places/PlaceFields"
import { LEVELS, NO_PLACE, type PlaceRow } from "@/features/places/places"
import { placeSchema } from "@/features/places/placeSchema"
import { useSave } from "@/hooks/useSave"
import { emailSchema, mobileSchema, nameSchema, requiredTextSchema, showFormError } from "@/lib/validation"
import type { CustomerOnBoardRequest, ProviderResponse, SingleResponse } from "@/types/api"

const schema = z.object({
  username: emailSchema,
  customerName: nameSchema,
  mobileNo: mobileSchema,
  place: placeSchema(LEVELS),
  addressLine: requiredTextSchema,
  landMark: z.string().trim().max(255, "Use at most 255 characters"),
})
type CustomerForm = z.infer<typeof schema>

type RegisterCustomerDialogProps = {
  provider: ProviderResponse
  /** Areas of this provider. Their IDs are different at every provider. */
  places: PlaceRow[] | undefined
  placesError?: unknown
  onClose: () => void
  onRegistered: (customerId: number) => void
}

/** Connects a person who already has an account with a provider, and saves the address */
export function RegisterCustomerDialog({ provider, places, placesError, onClose, onRegistered }: RegisterCustomerDialogProps) {
  const save = useSave((request: CustomerOnBoardRequest) => sendData<SingleResponse>("post", "/platform/crm/customer/on-board", request), ["/platform/crm/customer"])
  const { register, handleSubmit, setError, setValue, control, formState } = useForm<CustomerForm>({
    resolver: zodResolver(schema),
    defaultValues: { username: "", customerName: "", mobileNo: "", place: NO_PLACE, addressLine: "", landMark: "" },
  })
  const { errors, isSubmitting } = formState
  const place = useWatch({ control, name: "place" })

  async function submit({ place, landMark, ...form }: CustomerForm) {
    try {
      const { id } = await save.mutateAsync({
        ...form,
        tenantId: provider.tenantId,
        landMark: landMark || undefined,
        stateId: Number(place.stateId),
        districtId: Number(place.districtId),
        cityId: Number(place.cityId),
        areaId: Number(place.areaId),
      })
      toast.success(`${form.customerName} is now a customer of ${provider.providerName}`)
      onClose()
      if (id) onRegistered(id)
    } catch (error) {
      showFormError(error, setError, ["username", "customerName", "mobileNo", "addressLine", "landMark"], {
        404: "There is no account with this email. Invite the customer first. They must create their account before you can continue.",
        409: `This person is already a customer of ${provider.providerName}.`,
      })
    }
  }

  return (
    <Modal title="Register a customer" description={`For ${provider.providerName}. The person needs an account first: use "Invite customer".`} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Register customer" error={errors.root?.message}>
        <TextField label="Email of the account" type="email" autoComplete="off" error={errors.username?.message} {...register("username")} />
        <div className="grid gap-4 sm:grid-cols-2">
          <TextField label="Name" autoComplete="off" error={errors.customerName?.message} {...register("customerName")} />
          <TextField label="Mobile number" type="tel" autoComplete="off" error={errors.mobileNo?.message} {...register("mobileNo")} />
          <PlaceFields
            rows={places} loadError={placesError} levels={LEVELS} value={place} errors={errors.place}
            onChange={(newPlace) => setValue("place", newPlace, { shouldValidate: formState.isSubmitted })}
          />
        </div>
        <TextField label="House and street" autoComplete="off" error={errors.addressLine?.message} {...register("addressLine")} />
        <TextField label="Landmark (optional)" autoComplete="off" error={errors.landMark?.message} {...register("landMark")} />
      </DialogForm>
    </Modal>
  )
}
