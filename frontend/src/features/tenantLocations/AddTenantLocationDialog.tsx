import { zodResolver } from "@hookform/resolvers/zod"
import { useForm, useWatch } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { TextField } from "@/components/FormFields"
import { PlaceFields } from "@/features/places/PlaceFields"
import { LEVELS, NO_PLACE, type Level } from "@/features/places/places"
import { placeSchema } from "@/features/places/placeSchema"
import { useTenantPlaces } from "@/features/tenantLocations/useTenantLocations"
import { useSave } from "@/hooks/useSave"
import { nameSchema, pincodeSchema, showFormError } from "@/lib/validation"
import type { SingleResponse, TenantAreaRequest, TenantCityRequest, TenantDistrictRequest, TenantStateRequest } from "@/types/api"

function createSchema(level: Level, largerLevels: Level[]) {
  return z.object({ place: placeSchema(largerLevels), name: nameSchema, pincode: level === "area" ? pincodeSchema : z.string() })
}
type LocationForm = z.infer<ReturnType<typeof createSchema>>

/** The four requests have different field names */
function toRequest(level: Level, { place, name, pincode }: LocationForm): TenantStateRequest | TenantDistrictRequest | TenantCityRequest | TenantAreaRequest {
  if (level === "state") return { stateName: name }
  if (level === "district") return { districtName: name, stateId: Number(place.stateId) }
  if (level === "city") return { cityName: name, districtId: Number(place.districtId) }
  return { areaName: name, pincode, cityId: Number(place.cityId) }
}

/** Adds a state, district, city or area of the own provider */
export function AddTenantLocationDialog({ level, onClose }: { level: Level; onClose: () => void }) {
  const largerLevels = LEVELS.slice(0, LEVELS.indexOf(level))
  // For a new city the list of districts is enough: each row also contains its state
  const parents = useTenantPlaces(largerLevels.at(-1) ?? "state")
  const save = useSave((form: LocationForm) => sendData<SingleResponse>("post", `/tenant/${level}`, toRequest(level, form)), [`/tenant/${level}/`])
  const { register, handleSubmit, setError, setValue, control, formState } = useForm<LocationForm>({
    resolver: zodResolver(createSchema(level, largerLevels)),
    defaultValues: { place: NO_PLACE, name: "", pincode: "" },
  })
  const { errors, isSubmitting } = formState
  const place = useWatch({ control, name: "place" })

  async function submit(form: LocationForm) {
    try {
      await save.mutateAsync(form)
      toast.success(`${form.name} was added`)
      onClose()
    } catch (error) {
      showFormError(error, setError, ["pincode"], { 409: `There is already ${level === "area" ? "an" : "a"} ${level} with this name in this place.` })
    }
  }

  return (
    <Modal title={`Add ${level === "area" ? "an" : "a"} ${level}`} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Add" error={errors.root?.message}>
        <PlaceFields
          rows={parents.data} loadError={parents.error} levels={largerLevels} value={place} errors={errors.place}
          onChange={(newPlace) => setValue("place", newPlace, { shouldValidate: formState.isSubmitted })}
        />
        <TextField
          label="Name" autoComplete="off" error={errors.name?.message} {...register("name")}
          hint="Write it exactly like the service company, also capital letters. The name cannot be changed later."
        />
        {level === "area" && <TextField label="Pincode" inputMode="numeric" autoComplete="off" error={errors.pincode?.message} {...register("pincode")} />}
      </DialogForm>
    </Modal>
  )
}
