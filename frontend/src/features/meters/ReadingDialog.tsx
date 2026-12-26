import { zodResolver } from "@hookform/resolvers/zod"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { sendData } from "@/api/client"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { TextField } from "@/components/FormFields"
import { Spinner } from "@/components/Spinner"
import { Button } from "@/components/ui/button"
import { getReadingsUrl } from "@/features/meters/useMeters"
import { useSave } from "@/hooks/useSave"
import { formatDate, formatMonth, formatUnits, getLastMonths } from "@/lib/format"
import { getOwnLocation } from "@/lib/geolocation"
import { readingSchema, showFormError } from "@/lib/validation"
import type { MeterReadingRequest, MeterReadingResponseForBiller, MeterReadingUpdateRequest, SingleResponse } from "@/types/api"

/** Empty, or a number between -limit and limit */
function coordinateSchema(limit: number) {
  return z.string().trim().refine((text) => text === "" || (/^-?\d+(\.\d+)?$/.test(text) && Math.abs(Number(text)) <= limit), `Enter a number from -${limit} to ${limit}`)
}

function createSchema(previousReading: number) {
  return z
    .object({
      currentReading: readingSchema.refine((text) => Number(text) >= previousReading, `Cannot be lower than the previous reading, ${previousReading}`),
      latitude: coordinateSchema(90),
      longitude: coordinateSchema(180),
    })
    .refine(({ latitude, longitude }) => (latitude === "") === (longitude === ""), { path: ["longitude"], message: "Enter both numbers, or leave both empty" })
}

type ReadingDialogProps = {
  meterNo: string
  tenantId: string
  previousReading: number
  /** The reading to correct. Without it a new one is saved. */
  reading?: MeterReadingResponseForBiller
  onClose: () => void
}

/** The reading of this month (POST), or a correction before the bill (PATCH). Only the number can be corrected. */
export function ReadingDialog({ meterNo, tenantId, previousReading, reading, onClose }: ReadingDialogProps) {
  const save = useSave(
    (request: MeterReadingRequest | MeterReadingUpdateRequest) =>
      reading
        ? sendData<SingleResponse>("patch", `/platform/biller/meter/readings/${reading.meterReadingId}?tenantId=${tenantId}`, request)
        : sendData<SingleResponse>("post", `/platform/biller/meter/generate-reading?tenantId=${tenantId}`, request),
    [getReadingsUrl(meterNo)],
  )
  const { register, handleSubmit, setValue, setError, clearErrors, formState } = useForm({
    resolver: zodResolver(createSchema(previousReading)),
    defaultValues: { currentReading: reading ? String(reading.currentReading) : "", latitude: "", longitude: "" },
  })
  const { errors, isSubmitting } = formState
  const [isLocating, setIsLocating] = useState(false)

  async function fillLocation() {
    setIsLocating(true)
    clearErrors(["latitude", "longitude"])
    try {
      const { latitude, longitude } = await getOwnLocation()
      setValue("latitude", String(latitude))
      setValue("longitude", String(longitude))
    } catch (error) {
      setError("latitude", { message: (error as Error).message })
    } finally {
      setIsLocating(false)
    }
  }

  async function submit({ currentReading, latitude, longitude }: { currentReading: string; latitude: string; longitude: string }) {
    const location = latitude === "" ? {} : { latitude: Number(latitude), longitude: Number(longitude) }
    try {
      await save.mutateAsync(reading ? { currentReading: Number(currentReading) } : { meterNo, currentReading: Number(currentReading), ...location })
      toast.success(reading ? "The reading was corrected" : "The reading was saved")
      onClose()
    } catch (error) {
      showFormError(error, setError, ["currentReading", "latitude", "longitude"])
    }
  }

  return (
    <Modal
      title={reading ? "Correct the reading" : "Enter reading"} isOpen onClose={onClose}
      description={
        reading
          ? `Meter ${meterNo}, reading of ${formatMonth(reading.billingMonth)}. Possible until the bill is created.`
          : `Meter ${meterNo}, billing month ${formatMonth(getLastMonths(1)[0])}. The date is always today, ${formatDate(new Date().toISOString())}.`
      }
    >
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel="Save reading" error={errors.root?.message}>
        <TextField
          label="Number on the meter (kWh)" inputMode="numeric" autoComplete="off" error={errors.currentReading?.message} {...register("currentReading")}
          hint={`The complete number, not the used units. Previous reading: ${formatUnits(previousReading)}`}
        />
        {!reading && (
          <fieldset className="space-y-3">
            <legend className="text-sm font-medium">Location of the meter (optional)</legend>
            <Button type="button" size="sm" variant="outline" disabled={isLocating} onClick={() => void fillLocation()}>
              {isLocating && <Spinner />}Use my location
            </Button>
            <div className="grid items-start gap-3 sm:grid-cols-2">
              <TextField label="Latitude" autoComplete="off" error={errors.latitude?.message} {...register("latitude")} />
              <TextField label="Longitude" autoComplete="off" error={errors.longitude?.message} {...register("longitude")} />
            </div>
          </fieldset>
        )}
      </DialogForm>
    </Modal>
  )
}
