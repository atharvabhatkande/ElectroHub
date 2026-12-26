import { zodResolver } from "@hookform/resolvers/zod"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { ApiError } from "@/api/apiError"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { OptionsField } from "@/components/FormFields"
import type { Connection } from "@/features/installations/RequestsTab"
import { useAreas, type City } from "@/features/locations/useLocations"
import { useActiveStaff } from "@/features/staff/useActiveStaff"
import { useAllPages } from "@/hooks/useApiQuery"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, showFormError } from "@/lib/validation"
import type { CustomerMeterConnectionRequestDto, EmployeeServiceAreaResponse, SingleResponse } from "@/types/api"

const schema = z.object({ technicianId: choiceSchema })

type AssignTechnicianDialogProps = { connection: Connection; city: City; tenantId: string; onClose: () => void }

/** Sends a technician (POST), or another one instead (PATCH) */
export function AssignTechnicianDialog({ connection, city, tenantId, onClose }: AssignTechnicianDialogProps) {
  const { assignment, customerName, customerEmail, areaName, connectionId } = connection
  const [isReplacing, setIsReplacing] = useState(!!assignment)
  const technicians = useTechnicians(city, areaName)
  const save = useSave(
    (request: CustomerMeterConnectionRequestDto) => sendData<SingleResponse>(isReplacing ? "patch" : "post", "/platform/city-head/assign/technician", request),
    ["/platform/city-head"],
  )
  const { register, handleSubmit, setError, formState } = useForm({ resolver: zodResolver(schema), defaultValues: { technicianId: "" } })
  const { errors, isSubmitting } = formState

  async function submit({ technicianId }: z.infer<typeof schema>) {
    try {
      await save.mutateAsync({ tenantId, customerEmail, customerMeterConnectionId: connectionId, technicianId: Number(technicianId) })
      toast.success("The technician was assigned")
      onClose()
    } catch (error) {
      if (!isReplacing && error instanceof ApiError && error.status === 409) {
        // The own list does not contain jobs that an earlier city head has given
        setIsReplacing(true)
        setError("root", { message: "Somebody has already sent a technician for this meter. Submit again to send this person instead." })
        return
      }
      showFormError(error, setError, ["technicianId"])
    }
  }

  return (
    <Modal
      title={isReplacing ? "Change the technician" : "Send a technician"} isOpen onClose={onClose}
      description={assignment ? `${customerName}, ${areaName}. ${assignment.technicianName ?? "The present technician"} loses this job.` : `${customerName}, ${areaName}`}
    >
      <DialogForm
        onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} error={errors.root?.message}
        submitLabel={isReplacing ? "Change technician" : "Send technician"}
      >
        <OptionsField
          label="Technician" error={errors.technicianId?.message} loadError={technicians.error} {...register("technicianId")}
          options={technicians.data?.filter((person) => person.staffId !== assignment?.technicianId).map((person) => ({ value: person.staffId, label: `${person.fullName} (${person.email})` }))}
          emptyText={`No ${assignment ? "other " : ""}active technician works in ${areaName}. Add one on the service areas page.`}
        />
      </DialogForm>
    </Modal>
  )
}

/** Active technicians of an area. The request came from the provider, whose areas have other IDs. So the own area is found by its name. */
function useTechnicians(city: City, areaName: string) {
  const areas = useAreas()
  const area = areas.data?.find((other) => other.cityId === city.cityId && other.areaName.toLowerCase() === areaName.toLowerCase())
  const inArea = useAllPages<EmployeeServiceAreaResponse>(`/platform/service-area/employee/TECHNICIAN/area/${area?.areaId}`, {}, !!area)
  const active = useActiveStaff("TECHNICIAN")
  const isAreaUnknown = !!areas.data && !area
  return {
    error: areas.error ?? inArea.error ?? active.error,
    data: isAreaUnknown ? [] : inArea.data && active.data?.filter((person) => inArea.data?.some((other) => other.employeeId === person.staffId)),
  }
}
