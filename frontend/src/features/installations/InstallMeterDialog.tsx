import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { TextField } from "@/components/FormFields"
import { getAddressText } from "@/features/customers/CustomerDetails"
import { useSave } from "@/hooks/useSave"
import { readingSchema, showFormError } from "@/lib/validation"
import type { CustomerDetailsForInstallation, MeterInstallationRequest, SingleResponse } from "@/types/api"

const schema = z.object({ initialReading: readingSchema })

/** Finishes a job. The first bill counts from the initial reading. */
export function InstallMeterDialog({ job, tenantId, onClose }: { job: CustomerDetailsForInstallation; tenantId: string; onClose: () => void }) {
  const save = useSave(
    // The address needs the ID of the job, not the ID of the connection
    (request: MeterInstallationRequest) =>
      sendData<SingleResponse>("post", `/platform/technician/install-meter/connection/${job.meterConnectionRequestId}?tenantId=${tenantId}`, request),
    ["/platform/technician"],
  )
  const { register, handleSubmit, setError, formState } = useForm({ resolver: zodResolver(schema), defaultValues: { initialReading: "" } })
  const { errors, isSubmitting } = formState

  async function submit({ initialReading }: z.infer<typeof schema>) {
    try {
      await save.mutateAsync({ initialReading: Number(initialReading) })
      toast.success(`The meter of ${job.customerName} is installed`)
      onClose()
    } catch (error) {
      showFormError(error, setError, ["initialReading"], { 409: "This installation is already completed or was cancelled. Close this window and reload the page." })
    }
  }

  return (
    <Modal title={`Install the meter of ${job.customerName}`} description={`${job.meterType}. ${getAddressText(job.address)}`} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Finish installation" error={errors.root?.message}>
        <TextField
          label="Initial reading (kWh)" inputMode="numeric" autoComplete="off" error={errors.initialReading?.message} {...register("initialReading")}
          hint="The number that the meter shows now. It is not always 0. You cannot change it later."
        />
        <p className="text-muted-foreground text-sm">The system creates the meter number when you finish.</p>
      </DialogForm>
    </Modal>
  )
}
