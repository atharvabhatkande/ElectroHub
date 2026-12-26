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
import { providerNameSchema, showFormError } from "@/lib/validation"
import type { TenantResponse, TenantUpdateRequest, UpdateResponse } from "@/types/api"

const schema = z.object({ providerName: providerNameSchema })

export function RenameProviderDialog({ provider, onClose }: { provider: TenantResponse; onClose: () => void }) {
  const save = useSave((request: TenantUpdateRequest) => sendData<UpdateResponse>("patch", `/platform/tenant/${provider.tenantId}`, request), PROVIDER_URLS)
  const { register, handleSubmit, setError, formState } = useForm({ resolver: zodResolver(schema), defaultValues: { providerName: provider.providerName } })
  const { errors, isSubmitting } = formState

  async function submit(form: z.infer<typeof schema>) {
    try {
      await save.mutateAsync(form)
      toast.success("The new name was saved")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["providerName"], { 409: "There is already a provider with this name." })
    }
  }

  return (
    <Modal title={`Rename ${provider.providerName}`} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Save name" error={errors.root?.message}>
        <TextField label="Name of the provider" autoComplete="off" error={errors.providerName?.message} {...register("providerName")} />
      </DialogForm>
    </Modal>
  )
}
