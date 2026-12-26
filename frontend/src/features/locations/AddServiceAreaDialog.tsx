import { zodResolver } from "@hookform/resolvers/zod"
import { useForm, useWatch } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { getRoleLabel } from "@/auth/roles"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { OptionsField, SelectField } from "@/components/FormFields"
import { useAreas, type City } from "@/features/locations/useLocations"
import { toStaffOptions, useActiveStaff } from "@/features/staff/useActiveStaff"
import { useSave } from "@/hooks/useSave"
import { choiceSchema, showFormError } from "@/lib/validation"
import type { ServiceAreaRequest, SingleResponse } from "@/types/api"

const schema = z.object({
  cityId: choiceSchema,
  areaId: choiceSchema,
  serviceType: z.enum(["TECHNICIAN", "BILLER"]),
  employeeEmail: choiceSchema,
})
type ServiceAreaForm = z.infer<typeof schema>

/** Two dependent selections: the city decides about the areas, the kind of work about the people */
export function AddServiceAreaDialog({ cities, onClose }: { cities: City[]; onClose: () => void }) {
  const save = useSave((request: ServiceAreaRequest) => sendData<SingleResponse>("post", "/platform/service-area", request), ["/platform/service-area", "/platform/staff"])
  const { register, handleSubmit, setError, setValue, control, formState } = useForm<ServiceAreaForm>({
    resolver: zodResolver(schema),
    defaultValues: { cityId: cities.length === 1 ? String(cities[0].cityId) : "", areaId: "", serviceType: "TECHNICIAN", employeeEmail: "" },
  })
  const { errors, isSubmitting } = formState
  // useWatch draws the form again when these two values change
  const [cityId, serviceType] = useWatch({ control, name: ["cityId", "serviceType"] })
  const areas = useAreas()
  const staff = useActiveStaff(serviceType)

  async function submit({ areaId, serviceType, employeeEmail }: ServiceAreaForm) {
    try {
      await save.mutateAsync({ areaId: Number(areaId), serviceType, employeeEmail })
      toast.success("The person now works in this area")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["areaId", "employeeEmail"], { 409: "This person already works in this area." })
    }
  }

  return (
    <Modal title="Add a service area" description="A technician or biller can work in several areas." isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Add" error={errors.root?.message}>
        <SelectField label="City" error={errors.cityId?.message} {...register("cityId", { onChange: () => setValue("areaId", "") })}>
          <option value="">Please choose</option>
          {cities.map((city) => <option key={city.cityId} value={city.cityId}>{city.cityName}, {city.districtName}</option>)}
        </SelectField>
        <OptionsField
          label="Area" error={errors.areaId?.message} loadError={areas.error} disabled={!cityId} emptyText="This city has no areas yet. Add them on the locations page."
          options={areas.data?.filter((area) => !cityId || String(area.cityId) === cityId).map((area) => ({ value: area.areaId, label: `${area.areaName} (${area.pincode})` }))}
          {...register("areaId")}
        />
        <SelectField label="Work" {...register("serviceType", { onChange: () => setValue("employeeEmail", "") })}>
          <option value="TECHNICIAN">Technician</option>
          <option value="BILLER">Biller</option>
        </SelectField>
        <OptionsField
          label="Person" error={errors.employeeEmail?.message} loadError={staff.error} options={toStaffOptions(staff.data)}
          emptyText={`There is no active ${getRoleLabel(serviceType).toLowerCase()} yet. Invite somebody on the staff page.`} {...register("employeeEmail")}
        />
      </DialogForm>
    </Modal>
  )
}
