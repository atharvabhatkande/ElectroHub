import { useState } from "react"
import { Link } from "react-router"
import { Detail, Details } from "@/components/Details"
import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { EmptyState, ErrorState } from "@/components/States"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { getAddressText } from "@/features/customers/CustomerDetails"
import { ReadingDialog } from "@/features/meters/ReadingDialog"
import { ReadingHistory } from "@/features/meters/ReadingHistory"
import { UnbilledReading } from "@/features/meters/UnbilledReading"
import { useMeters, useReadings } from "@/features/meters/useMeters"
import { formatDate, formatMoney, formatRate, formatUnits, getLastMonths } from "@/lib/format"
import type { MeterReadingResponseForBiller } from "@/types/api"

type MeterViewProps = { tenantId: string; areaName: string; meterNo: string; onBack: () => void }

/** One meter of the biller: its data, readings without a bill, and the history */
export function MeterView({ tenantId, areaName, meterNo, onBack }: MeterViewProps) {
  const meters = useMeters(tenantId, areaName)
  const readings = useReadings(tenantId, meterNo)
  const [isEntering, setIsEntering] = useState(false)
  const [correcting, setCorrecting] = useState<MeterReadingResponseForBiller>()

  const found = meters.data?.find((other) => other.meter.customerMeterNo === meterNo)
  const error = meters.error ?? readings.error
  const back = <Button variant="outline" onClick={onBack}>All meters</Button>

  if (error) {
    return <><PageHeader title={`Meter ${meterNo}`} actions={back} /><ErrorState error={error} onRetry={() => { void meters.refetch(); void readings.refetch() }} /></>
  }
  if (meters.data && !found) return <><PageHeader title={`Meter ${meterNo}`} actions={back} /><EmptyState title="This meter is not in the chosen area" /></>
  if (!found || !readings.data) return <><PageHeader title={`Meter ${meterNo}`} actions={back} /><Skeleton className="h-64" /></>

  const { meter, customerName, customerEmail, address } = found
  const latest = readings.data.at(0)
  // The same number that the backend compares with: the highest reading, or the number on the day of the installation
  const previousReading = readings.data.length > 0 ? Math.max(...readings.data.map((reading) => reading.currentReading)) : meter.initialReading
  const isReadThisMonth = latest?.billingMonth === getLastMonths(1)[0]
  const billsAddress = `/bills?${new URLSearchParams({ provider: tenantId, area: areaName, meter: meterNo })}`

  return (
    <>
      <PageHeader
        title={`Meter ${meterNo}`} description={customerName}
        actions={<>{back}<Button variant="outline" asChild><Link to={billsAddress}>Bills of this meter</Link></Button></>}
      />
      <div className="space-y-4">
        {isReadThisMonth ? (
          <Message type="info">This month's reading is saved. A meter has one reading per calendar month.</Message>
        ) : (
          <Card>
            <CardContent className="flex flex-wrap items-center justify-between gap-3">
              <p className="text-sm">No reading this month yet. A meter has one reading per calendar month.</p>
              <Button onClick={() => setIsEntering(true)}>Enter reading</Button>
            </CardContent>
          </Card>
        )}
        {readings.data.filter((reading) => !reading.billed).map((reading) => (
          <UnbilledReading
            key={reading.meterReadingId} reading={reading} meter={meter} tenantId={tenantId} areaName={areaName}
            onCorrect={reading === latest ? () => setCorrecting(reading) : undefined}
          />
        ))}
        <Card>
          <CardHeader><CardTitle>Meter and customer</CardTitle></CardHeader>
          <CardContent>
            <Details>
              <Detail label="Customer">{customerName}</Detail>
              <Detail label="Email">{customerEmail}</Detail>
              <Detail label="Address">{getAddressText(address)}</Detail>
              <Detail label="Status"><StatusBadge status={meter.meterStatus} /></Detail>
              <Detail label="Meter type">{meter.meterType}</Detail>
              <Detail label="Installed">{formatDate(meter.installationDate)}</Detail>
              <Detail label="Initial reading">{formatUnits(meter.initialReading)}</Detail>
              <Detail label="Latest reading">{latest ? formatUnits(latest.currentReading) : "None yet"}</Detail>
              <Detail label="Present rate">{meter.ratePerUnit ? formatRate(meter.ratePerUnit) : "Not set by the provider"}</Detail>
              <Detail label="Present fixed charge">{meter.fixedCharge === null ? "Not set by the provider" : formatMoney(meter.fixedCharge)}</Detail>
              <Detail label="Photos for each reading">
                {meter.photosRequired ? `${meter.photosRequired}, with at least ${meter.photosInterval} seconds between two` : "None needed"}
              </Detail>
            </Details>
          </CardContent>
        </Card>
        <ReadingHistory readings={readings.data} meter={meter} tenantId={tenantId} />
      </div>
      {isEntering && <ReadingDialog meterNo={meterNo} tenantId={tenantId} previousReading={previousReading} onClose={() => setIsEntering(false)} />}
      {correcting && (
        <ReadingDialog
          meterNo={meterNo} tenantId={tenantId} previousReading={correcting.previousReading} reading={correcting} onClose={() => setCorrecting(undefined)}
        />
      )}
    </>
  )
}
