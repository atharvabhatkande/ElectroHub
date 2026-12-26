import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { TextField } from "@/components/FormFields"
import { PROVIDER_URLS } from "@/features/providers/useProviders"
import { useSave } from "@/hooks/useSave"
import { emailSchema, providerNameSchema, showFormError } from "@/lib/validation"
import type { SingleResponse, TenantOnBoardRequest } from "@/types/api"

const schema = z.object({ providerName: providerNameSchema, tenantPocEmail: emailSchema })

/** One request does everything: the backend creates the database schema of the provider and invites the contact person */
export function AddProviderDialog({ onClose }: { onClose: () => void }) {
  const save = useSave((request: TenantOnBoardRequest) => sendData<SingleResponse>("post", "/platform/tenant/onboard", request), PROVIDER_URLS)
  const { register, handleSubmit, setError, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { providerName: "", tenantPocEmail: "" },
  })
  const { errors, isSubmitting } = formState

  async function submit(form: z.infer<typeof schema>) {
    try {
      await save.mutateAsync(form)
      toast.success(`${form.providerName} was added. ${form.tenantPocEmail} received an invitation.`)
      onClose()
    } catch (error) {
      showFormError(error, setError, ["providerName", "tenantPocEmail"], { 409: "There is already a provider with this name." })
    }
  }

  return (
    <Modal title="Add a provider" description="This can take some seconds, because the provider gets its own data storage." isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Add provider" error={errors.root?.message}>
        <TextField label="Name of the provider" autoComplete="off" error={errors.providerName?.message} {...register("providerName")} />
        <TextField
          label="Email of the contact person" type="email" autoComplete="off" error={errors.tenantPocEmail?.message}
          hint="This person receives an invitation, and then invites the staff of the provider." {...register("tenantPocEmail")}
        />
      </DialogForm>
    </Modal>
  )
}
