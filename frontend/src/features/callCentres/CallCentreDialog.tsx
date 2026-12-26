import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { OptionsField, TextField } from "@/components/FormFields"
import { useTenantStates } from "@/features/tenantLocations/useTenantLocations"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, nameSchema, showFormError } from "@/lib/validation"
import type { BpoRequest, BpoResponse, BpoUpdateRequest } from "@/types/api"

const schema = z.object({ bpoName: nameSchema, stateId: choiceSchema })
type CallCentreForm = z.infer<typeof schema>

type CallCentreDialogProps = {
  /** Without it, a new call centre is created */
  centre?: BpoResponse
  centres: BpoResponse[]
  onClose: () => void
}

/** Adds a call centre or renames it. The state cannot be changed later. */
export function CallCentreDialog({ centre, centres, onClose }: CallCentreDialogProps) {
  const states = useTenantStates(!centre)
  const save = useSave(
    ({ bpoName, stateId }: CallCentreForm) =>
      centre
        ? sendData("patch", `/tenant/bpo/${centre.bpoId}`, { bpoName } satisfies BpoUpdateRequest)
        : sendData("post", "/tenant/bpo", { bpoName, stateId: Number(stateId) } satisfies BpoRequest),
    ["/tenant/bpo"],
  )
  const { register, handleSubmit, setError, formState } = useForm<CallCentreForm>({
    resolver: zodResolver(schema),
    defaultValues: { bpoName: centre?.bpoName ?? "", stateId: centre ? String(centre.stateId) : "" },
  })
  const { errors, isSubmitting } = formState
  const freeStates = states.data?.filter((state) => !centres.some((other) => other.stateId === state.stateId))

  async function submit(form: CallCentreForm) {
    try {
      await save.mutateAsync(form)
      toast.success(`${form.bpoName} was saved`)
      onClose()
    } catch (error) {
      showFormError(error, setError, ["bpoName", "stateId"], { 409: "This state already has a call centre." })
    }
  }

  return (
    <Modal title={centre ? `Rename ${centre.bpoName}` : "Add a call centre"} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Save" error={errors.root?.message}>
        <TextField label="Name" autoComplete="off" error={errors.bpoName?.message} {...register("bpoName")} />
        {!centre && (
          <OptionsField
            label="State" error={errors.stateId?.message} loadError={states.error} {...register("stateId")}
            options={freeStates?.map((state) => ({ value: state.stateId, label: state.stateName }))}
            emptyText="Every state has a call centre already. Add a new state on the locations page first."
          />
        )}
      </DialogForm>
    </Modal>
  )
}
