import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { SelectField } from "@/components/FormFields"
import { ErrorState } from "@/components/States"
import { Skeleton } from "@/components/ui/skeleton"
import { toProviderOptions, useProviders } from "@/features/providers/useProviders"
import { toStaffOptions, useActiveStaff } from "@/features/staff/useActiveStaff"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, showFormError } from "@/lib/validation"
import type { PortfolioAssignRequest, PortfolioResponse, PortfolioUpdateRequest, SingleResponse, StaffResponse, TenantResponse } from "@/types/api"

const schema = z.object({ tenantId: choiceSchema, salesPersonEmail: choiceSchema, status: z.enum(["active", "inactive"]) })
type PortfolioForm = z.infer<typeof schema>

type PortfolioDialogProps = {
  /** Without it, a new portfolio is created */
  portfolio?: PortfolioResponse
  onClose: () => void
}

/** Loads the two lists first, so the select boxes can show the present values from the beginning */
export function PortfolioDialog({ portfolio, onClose }: PortfolioDialogProps) {
  const providers = useProviders()
  const salesPeople = useActiveStaff("SALES")
  const error = providers.error ?? salesPeople.error
  return (
    <Modal
      title={portfolio ? "Change the portfolio" : "Assign a sales person"} isOpen onClose={onClose}
      description="Sales can work with a provider only while the portfolio is active, or if they added the provider themselves."
    >
      {error ? (
        <ErrorState error={error} />
      ) : providers.data && salesPeople.data ? (
        <PortfolioFields portfolio={portfolio} providers={providers.data} salesPeople={salesPeople.data} onClose={onClose} />
      ) : (
        <Skeleton className="h-40" />
      )}
    </Modal>
  )
}

function PortfolioFields({ portfolio, providers, salesPeople, onClose }: PortfolioDialogProps & { providers: TenantResponse[]; salesPeople: StaffResponse[] }) {
  const save = useSave(
    ({ tenantId, salesPersonEmail, status }: PortfolioForm) => {
      if (!portfolio) return sendData<SingleResponse>("post", "/platform/portfolio", { tenantId, salesPersonEmail } satisfies PortfolioAssignRequest)
      // The backend checks a sent person again. A disabled person must not prevent that the portfolio is deactivated, so send only changes.
      const newPerson = salesPersonEmail === portfolio.salesPersonEmail ? undefined : salesPersonEmail
      const request: PortfolioUpdateRequest = { tenantId, salesPersonEmail: newPerson, isActive: status === "active" }
      return sendData<SingleResponse>("patch", `/platform/portfolio/${portfolio.portfolioId}`, request)
    },
    ["/platform/portfolio", "/platform/tenant/"],
  )
  const { register, handleSubmit, setError, formState } = useForm<PortfolioForm>({
    resolver: zodResolver(schema),
    defaultValues: {
      tenantId: portfolio?.tenantResponse.tenantId ?? "",
      salesPersonEmail: portfolio?.salesPersonEmail ?? "",
      status: portfolio && !portfolio.active ? "inactive" : "active",
    },
  })
  const { errors, isSubmitting } = formState

  const people = toStaffOptions(salesPeople) ?? []
  const presentPerson = portfolio?.salesPersonEmail
  if (presentPerson && !people.some((person) => person.value === presentPerson)) {
    people.unshift({ value: presentPerson, label: `${presentPerson} (disabled)` })
  }

  async function submit(form: PortfolioForm) {
    try {
      await save.mutateAsync(form)
      toast.success("The portfolio was saved")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["tenantId", "salesPersonEmail"], { 409: "This person already has a portfolio for this provider. Change that one instead." })
    }
  }

  return (
    <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel={portfolio ? "Save" : "Assign"} error={errors.root?.message}>
      <SelectField label="Provider" error={errors.tenantId?.message} {...register("tenantId")}>
        <option value="">Please choose</option>
        {toProviderOptions(providers)?.map(({ value, label }) => <option key={value} value={value}>{label}</option>)}
      </SelectField>
      <SelectField
        label="Sales person" error={errors.salesPersonEmail?.message} {...register("salesPersonEmail")}
        hint={people.length === 0 ? "There is no active sales person yet. Invite somebody on the staff page." : undefined}
      >
        <option value="">Please choose</option>
        {people.map(({ value, label }) => <option key={value} value={value}>{label}</option>)}
      </SelectField>
      {portfolio && (
        <SelectField label="Status" {...register("status")}>
          <option value="active">Active</option>
          <option value="inactive">Inactive</option>
        </SelectField>
      )}
    </DialogForm>
  )
}
