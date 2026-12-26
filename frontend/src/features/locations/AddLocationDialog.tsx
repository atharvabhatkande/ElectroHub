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
import { choiceSchema, emailSchema, nameSchema, showFormError } from "@/lib/validation"
import type { CityRequest, DistrictRequest, SingleResponse, StateRequest } from "@/types/api"

type Kind = "state" | "district" | "city"
type LocationForm = { parentId: string; name: string; headEmail: string }

const schema = z.object({ parentId: z.string(), name: nameSchema, headEmail: emailSchema })
const schemaWithParent = schema.extend({ parentId: choiceSchema })
const PARENT_LABEL = { state: "", district: "State", city: "District" }

/** The three requests mean the same but have different field names */
function toRequest(kind: Kind, { parentId, name, headEmail }: LocationForm): StateRequest | DistrictRequest | CityRequest {
  if (kind === "state") return { name, stateHeadEmail: headEmail }
  if (kind === "district") return { stateId: Number(parentId), districtName: name, districtHeadEmail: headEmail }
  return { districtId: Number(parentId), cityName: name, cityHeadEmail: headEmail }
}

/** Adds a state, district or city together with its head. "parents" are the places where the user may add something. */
export function AddLocationDialog({ kind, parents = [], onClose }: { kind: Kind; parents?: Option[]; onClose: () => void }) {
  const save = useSave((form: LocationForm) => sendData<SingleResponse>("post", `/platform/${kind}`, toRequest(kind, form)), LOCATION_URLS)
  const { register, handleSubmit, setError, formState } = useForm<LocationForm>({
    resolver: zodResolver(kind === "state" ? schema : schemaWithParent),
    defaultValues: { parentId: parents.length === 1 ? String(parents[0].value) : "", name: "", headEmail: "" },
  })
  const { errors, isSubmitting } = formState

  async function submit(form: LocationForm) {
    try {
      await save.mutateAsync(form)
      toast.success(`${form.name} was added`)
      onClose()
    } catch (error) {
      showFormError(error, setError, [], { 409: `There is already a ${kind} with this name${kind === "state" ? "" : " in this place"}.` })
    }
  }

  return (
    <Modal title={`Add a ${kind}`} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Add" error={errors.root?.message}>
        {kind !== "state" && (
          <SelectField label={PARENT_LABEL[kind]} error={errors.parentId?.message} {...register("parentId")}>
            <option value="">Please choose</option>
            {parents.map(({ value, label }) => <option key={value} value={value}>{label}</option>)}
          </SelectField>
        )}
        <TextField label="Name" autoComplete="off" error={errors.name?.message} {...register("name")} />
        <TextField
          label={`Email of the ${kind} head`} type="email" autoComplete="off" error={errors.headEmail?.message}
          hint={`A registered ${kind} head is assigned at once. Somebody new receives an invitation and becomes the head after the registration.`}
          {...register("headEmail")}
        />
      </DialogForm>
    </Modal>
  )
}
