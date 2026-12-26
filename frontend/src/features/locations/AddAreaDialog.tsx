import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { SelectField, TextField, type Option } from "@/components/FormFields"
import { LOCATION_URLS } from "@/features/locations/useLocations"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, nameSchema, pincodeSchema, showFormError } from "@/lib/validation"
import type { AreaRequest, SingleResponse } from "@/types/api"

const schema = z.object({
  cityId: choiceSchema,
  areaName: nameSchema,
  pincode: pincodeSchema,
})
type AreaForm = z.infer<typeof schema>

export function AddAreaDialog({ cities, onClose }: { cities: Option[]; onClose: () => void }) {
  const save = useSave((request: AreaRequest) => sendData<SingleResponse>("post", "/platform/area", request), LOCATION_URLS)
  const { register, handleSubmit, setError, formState } = useForm<AreaForm>({
    resolver: zodResolver(schema),
    defaultValues: { cityId: cities.length === 1 ? String(cities[0].value) : "", areaName: "", pincode: "" },
  })
  const { errors, isSubmitting } = formState

  async function submit(form: AreaForm) {
    try {
      await save.mutateAsync({ ...form, cityId: Number(form.cityId) })
      toast.success(`${form.areaName} was added`)
      onClose()
    } catch (error) {
      showFormError(error, setError, ["areaName", "pincode", "cityId"], { 409: "This city already has an area with this name." })
    }
  }

  return (
    <Modal title="Add an area" isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Add" error={errors.root?.message}>
        <SelectField label="City" error={errors.cityId?.message} {...register("cityId")}>
          <option value="">Please choose</option>
          {cities.map(({ value, label }) => <option key={value} value={value}>{label}</option>)}
        </SelectField>
        <TextField label="Name" autoComplete="off" error={errors.areaName?.message} {...register("areaName")} />
        <TextField label="Pincode" inputMode="numeric" autoComplete="off" error={errors.pincode?.message} {...register("pincode")} />
      </DialogForm>
    </Modal>
  )
}
