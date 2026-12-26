import { zodResolver } from "@hookform/resolvers/zod"
import { useForm, useWatch } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { useCurrentUser } from "@/auth/AuthContext"
import { getInvitableRoles, getRoleLabel, HEAD_ROLES, type Role } from "@/auth/roles"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { OptionsField, SelectField, TextField } from "@/components/FormFields"
import { toProviderOptions, useProviders } from "@/features/providers/useProviders"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, emailSchema, showFormError } from "@/lib/validation"
import type { InvitationRequest, InvitationResponse, TenantInvitationRequest } from "@/types/api"

const schema = z
  .object({ role: choiceSchema, email: emailSchema, tenantId: z.string() })
  .refine((form) => form.role !== "POC" || form.tenantId !== "", { path: ["tenantId"], message: "Please choose" })
type InviteForm = z.infer<typeof schema>

/**
 * Invites staff on both sides. The kind of login decides about the address, the own role about the roles in the list.
 * "onlyRole" offers a single role: customers on the customer page, and the contact person (POC) of "providerId".
 */
export function InviteDialog({ onlyRole, providerId, onClose }: { onlyRole?: Role; providerId?: string; onClose: () => void }) {
  const user = useCurrentUser()
  const url = `/${user.kind}/invite`
  const roles = onlyRole ? [onlyRole] : getInvitableRoles(user.role)
  const save = useSave((request: InvitationRequest | TenantInvitationRequest) => sendData<InvitationResponse>("post", url, request), [url])

  const { register, handleSubmit, setError, control, formState } = useForm<InviteForm>({
    resolver: zodResolver(schema),
    defaultValues: { role: roles.length === 1 ? roles[0] : "", email: "", tenantId: providerId ?? "" },
  })
  const { errors, isSubmitting } = formState
  const role = useWatch({ control, name: "role" }) as Role
  const needsProvider = user.kind === "platform" && role === "POC"
  const providers = useProviders(needsProvider && !providerId)

  async function submit(form: InviteForm) {
    const request = { email: form.email, role: form.role, ...(needsProvider && { tenantId: form.tenantId }) }
    try {
      await save.mutateAsync(request as InvitationRequest)
      toast.success(`The invitation was sent to ${form.email}`)
      onClose()
    } catch (error) {
      showFormError(error, setError, ["email", "role"], { 409: "There is already an account with this email." })
    }
  }

  return (
    <Modal
      title={onlyRole === "CUSTOMER" ? "Invite a customer" : providerId ? "Invite the contact person" : "Invite somebody"} isOpen onClose={onClose}
      description="The person receives an email with a link and a code. The code works once and for 50 minutes."
    >
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Send invitation" error={errors.root?.message}>
        <SelectField
          label="Role" error={errors.role?.message} {...register("role")}
          hint={HEAD_ROLES.includes(role) ? "Without a location. For a new location, add the location instead: this invites its head. Or choose this person as head after the registration." : undefined}
        >
          <option value="">Please choose</option>
          {roles.map((option) => <option key={option} value={option}>{getRoleLabel(option)}</option>)}
        </SelectField>
        {needsProvider && !providerId && (
          <OptionsField
            label="Provider" error={errors.tenantId?.message} loadError={providers.error} emptyText="There is no active provider yet."
            options={toProviderOptions(providers.data?.filter((provider) => provider.active))}
            {...register("tenantId")}
          />
        )}
        <TextField label="Email" type="email" autoComplete="off" error={errors.email?.message} {...register("email")} />
      </DialogForm>
    </Modal>
  )
}
