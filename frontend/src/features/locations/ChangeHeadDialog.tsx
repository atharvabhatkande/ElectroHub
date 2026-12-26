import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { getRoleLabel, type Role } from "@/auth/roles"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { OptionsField } from "@/components/FormFields"
import { LOCATION_URLS } from "@/features/locations/useLocations"
import { toStaffOptions, useActiveStaff } from "@/features/staff/useActiveStaff"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, showFormError } from "@/lib/validation"
import type { SingleResponse } from "@/types/api"

const schema = z.object({ email: choiceSchema })

const HEAD_ROLE: Record<"state" | "district" | "city", Role> = { state: "STATE_HEAD", district: "DISTRICT_HEAD", city: "CITY_HEAD" }

type ChangeHeadDialogProps = { kind: "state" | "district" | "city"; id: number; name: string; currentHead: string; onClose: () => void }

/** Gives a location to another registered head */
export function ChangeHeadDialog({ kind, id, name, currentHead, onClose }: ChangeHeadDialogProps) {
  const role = HEAD_ROLE[kind]
  const heads = useActiveStaff(role)
  const save = useSave(
    (email: string) => sendData<SingleResponse>("patch", `/platform/${kind}/${id}/assign/${kind}-head`, { [`${kind}HeadEmail`]: email }),
    LOCATION_URLS,
  )
  const { register, handleSubmit, setError, formState } = useForm({ resolver: zodResolver(schema), defaultValues: { email: "" } })
  const { errors, isSubmitting } = formState

  async function submit({ email }: z.infer<typeof schema>) {
    try {
      await save.mutateAsync(email)
      toast.success(`${name} has a new head`)
      onClose()
    } catch (error) {
      showFormError(error, setError, [])
    }
  }

  return (
    <Modal title={`Change the head of ${name}`} description={`The present head loses access to ${name}.`} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Change head" error={errors.root?.message}>
        <OptionsField
          label={`New ${getRoleLabel(role).toLowerCase()}`} error={errors.email?.message} loadError={heads.error}
          options={toStaffOptions(heads.data?.filter((head) => head.email !== currentHead))}
          emptyText="Nobody else has this role yet. Invite somebody on the staff page first."
          {...register("email")}
        />
      </DialogForm>
    </Modal>
  )
}
