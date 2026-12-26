import { useState } from "react"
import { useNavigate } from "react-router"
import { sendData } from "@/api/client"
import { ConfirmDialog } from "@/components/Dialogs"
import { Message } from "@/components/Message"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { ReadingDetails } from "@/features/meters/ReadingDetails"
import { ReadingPhotos, usePhotos } from "@/features/meters/ReadingPhotos"
import { useSave } from "@/hooks/useSave"
import { formatMoney, formatMonth, formatRate, formatUnits } from "@/lib/format"
import type { CustomerMeterBillRequest, MeterReadingResponseForBiller, MeterResponseForBill, SingleResponse } from "@/types/api"

type UnbilledReadingProps = {
  reading: MeterReadingResponseForBiller
  meter: MeterResponseForBill
  tenantId: string
  areaName: string
  /** Missing for older readings: the backend corrects only the latest one */
  onCorrect?: () => void
}

/** A reading that still needs photos or its bill */
export function UnbilledReading({ reading, meter, tenantId, areaName, onCorrect }: UnbilledReadingProps) {
  const navigate = useNavigate()
  const [isAsking, setIsAsking] = useState(false)
  // The same query as in ReadingPhotos. TanStack Query sends only one request for both.
  const photos = usePhotos(reading.meterReadingId, tenantId)
  const createBill = useSave(
    (request: CustomerMeterBillRequest) => sendData<SingleResponse>("post", `/platform/biller/meter/generate-bill?tenantId=${tenantId}`, request),
    ["/platform/biller"],
  )
  const { ratePerUnit, fixedCharge } = meter
  const hasTariff = !!ratePerUnit && fixedCharge !== null
  const missingPhotos = photos.data && Math.max((meter.photosRequired ?? 0) - photos.data.length, 0)
  const month = formatMonth(reading.billingMonth)

  async function create() {
    const { id, message } = await createBill.mutateAsync({ meterNo: reading.meterNo, meterReadingId: reading.meterReadingId })
    // The message also says if the bill was saved but its email could not be sent. So the next page shows it.
    void navigate(`/bills?${new URLSearchParams({ provider: tenantId, area: areaName, bill: String(id) })}`, { state: { message } })
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex flex-wrap items-center gap-2">Reading of {month} <StatusBadge status="NOT_BILLED" /></CardTitle>
      </CardHeader>
      <CardContent className="space-y-5">
        <ReadingDetails reading={reading} />
        <ReadingPhotos reading={reading} meter={meter} tenantId={tenantId} />
        {!hasTariff && <Message type="error">The provider has not set the rate or the fixed charge of this meter type. Without them no bill is possible.</Message>}
        <div className="flex flex-wrap items-center gap-2">
          <Button disabled={!hasTariff || missingPhotos !== 0} onClick={() => setIsAsking(true)}>Create bill</Button>
          {onCorrect && <Button variant="outline" onClick={onCorrect}>Correct reading</Button>}
          {!!missingPhotos && <span className="text-muted-foreground text-sm">{missingPhotos} more {missingPhotos === 1 ? "photo is" : "photos are"} needed for the bill</span>}
        </div>
      </CardContent>
      {hasTariff && (
        <ConfirmDialog
          title={`Create the bill for ${month}?`} confirmLabel="Create bill" isDestructive={false} isOpen={isAsking} onClose={() => setIsAsking(false)} onConfirm={create}
          text={`The meter went from ${formatUnits(reading.previousReading)} to ${formatUnits(reading.currentReading)}. The present rate is ${formatRate(ratePerUnit)}, the fixed charge ${formatMoney(fixedCharge)}. The system adds the tax, calculates the total and sends the bill to the customer. A bill cannot be changed.`}
        />
      )}
    </Card>
  )
}
