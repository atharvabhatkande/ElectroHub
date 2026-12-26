import { useState } from "react"
import type { Column } from "@/components/DataTable"
import { Modal } from "@/components/Dialogs"
import { LocalTable } from "@/components/LocalTable"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { ReadingDetails } from "@/features/meters/ReadingDetails"
import { ReadingPhotos } from "@/features/meters/ReadingPhotos"
import { formatDate, formatMonth, formatUnits } from "@/lib/format"
import type { MeterReadingResponseForBiller, MeterResponseForBill } from "@/types/api"

type ReadingHistoryProps = { readings: MeterReadingResponseForBiller[]; meter: MeterResponseForBill; tenantId: string }

export function ReadingHistory({ readings, meter, tenantId }: ReadingHistoryProps) {
  const [opened, setOpened] = useState<MeterReadingResponseForBiller>()
  const columns: Column<MeterReadingResponseForBiller>[] = [
    { header: "Month", cell: (reading) => formatMonth(reading.billingMonth) },
    { header: "Read on", cell: (reading) => formatDate(reading.readingDate) },
    { header: "Previous", cell: (reading) => formatUnits(reading.previousReading) },
    { header: "Current", cell: (reading) => formatUnits(reading.currentReading) },
    { header: "Bill", cell: (reading) => <StatusBadge status={reading.billed ? "BILLED" : "NOT_BILLED"} /> },
    {
      header: "Actions",
      // The card above already shows a reading without a bill
      cell: (reading) => reading.billed && <Button size="sm" variant="outline" aria-label={`Details of ${formatMonth(reading.billingMonth)}`} onClick={() => setOpened(reading)}>Details</Button>,
    },
  ]
  return (
    <section aria-labelledby="history" className="space-y-3">
      <h2 id="history" className="font-semibold">Reading history</h2>
      <LocalTable columns={columns} rows={readings} getRowId={(reading) => reading.meterReadingId} emptyTitle="No readings yet" emptyText="The first bill counts from the initial reading." />
      {opened && (
        <Modal title={`Reading of ${formatMonth(opened.billingMonth)}`} description={`Meter ${opened.meterNo}`} isOpen onClose={() => setOpened(undefined)}>
          <ReadingDetails reading={opened} />
          <ReadingPhotos reading={opened} meter={meter} tenantId={tenantId} />
        </Modal>
      )}
    </section>
  )
}
