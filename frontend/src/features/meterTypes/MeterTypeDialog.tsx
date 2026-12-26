import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { TextField } from "@/components/FormFields"
import { useSave } from "@/hooks/useSave"
import { countSchema, requiredTextSchema, showFormError } from "@/lib/validation"
import type { MeterTypeRequest, MeterTypeResponse, SingleResponse } from "@/types/api"

const schema = z.object({
  meterName: requiredTextSchema,
  description: requiredTextSchema,
  ratePerUnit: z.string().trim()
    .regex(/^\d{1,8}(\.\d{1,4})?$/, "Enter a rate such as 8.55, with at most 4 decimals")
    .refine((rate) => Number(rate) > 0, "Must be more than 0"),
  fixedCharge: z.string().trim().regex(/^\d{1,8}(\.\d{1,2})?$/, "Enter an amount such as 50 or 50.75. 0 is allowed"),
  photosRequired: countSchema,
  photosInterval: countSchema,
})
type MeterTypeForm = z.infer<typeof schema>

/** Adds a meter type, or changes the given one */
export function MeterTypeDialog({ meterType, onClose }: { meterType?: MeterTypeResponse; onClose: () => void }) {
  const save = useSave(
    (request: MeterTypeRequest) =>
      meterType
        ? sendData<SingleResponse>("patch", "/tenant/meter-type", { ...request, meterTypeId: meterType.meterTypeId })
        : sendData<SingleResponse>("post", "/tenant/meter-type", request),
    ["/tenant/meter-type"],
  )
  const { register, handleSubmit, setError, formState } = useForm<MeterTypeForm>({
    resolver: zodResolver(schema),
    defaultValues: {
      meterName: meterType?.meterTypeName ?? "",
      description: meterType?.description ?? "",
      ratePerUnit: String(meterType?.ratePerUnit ?? ""),
      fixedCharge: String(meterType?.fixedCharge ?? ""),
      photosRequired: String(meterType?.photosRequired ?? 0),
      photosInterval: String(meterType?.photosInterval ?? 0),
    },
  })
  const { errors, isSubmitting } = formState

  async function submit(form: MeterTypeForm) {
    try {
      await save.mutateAsync({
        meterName: form.meterName,
        description: form.description,
        ratePerUnit: Number(form.ratePerUnit),
        fixedCharge: Number(form.fixedCharge),
        photosRequired: Number(form.photosRequired),
        photosInterval: Number(form.photosInterval),
      })
      toast.success(`${form.meterName} was saved`)
      onClose()
    } catch (error) {
      showFormError(error, setError, ["meterName", "description", "ratePerUnit", "fixedCharge", "photosRequired", "photosInterval"], {
        409: "There is already a meter type with this name.",
      })
    }
  }

  return (
    <Modal title={meterType ? `Change ${meterType.meterTypeName}` : "Add a meter type"} description="These rates are used for the electricity bills of the customers." isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Save" error={errors.root?.message}>
        <TextField label="Name" autoComplete="off" error={errors.meterName?.message} {...register("meterName")} />
        <TextField label="Description" autoComplete="off" error={errors.description?.message} {...register("description")} />
        <div className="grid gap-4 sm:grid-cols-2">
          <TextField label="Rate (₹ per kWh)" inputMode="decimal" autoComplete="off" error={errors.ratePerUnit?.message} {...register("ratePerUnit")} />
          <TextField label="Fixed charge per bill (₹)" inputMode="decimal" autoComplete="off" error={errors.fixedCharge?.message} {...register("fixedCharge")} />
          <TextField label="Photos per reading" inputMode="numeric" autoComplete="off" error={errors.photosRequired?.message} hint="0 means that no photo is needed." {...register("photosRequired")} />
          <TextField label="Seconds between two photos" inputMode="numeric" autoComplete="off" error={errors.photosInterval?.message} {...register("photosInterval")} />
        </div>
      </DialogForm>
    </Modal>
  )
}
