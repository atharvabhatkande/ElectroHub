import type { ReactNode } from "react"
import { Detail, Details } from "@/components/Details"
import { StatusBadge } from "@/components/StatusBadge"
import { Card, CardContent } from "@/components/ui/card"
import { formatDate, formatMoney, formatMonth, formatRate, formatUnits } from "@/lib/format"
import type { CustomerMeterBillResponse } from "@/types/api"

/** One bill, also for printing. Every number is stored in the bill. Nothing is calculated here, so an old bill never changes with a new rate. */
export function BillView({ bill, providerName }: { bill: CustomerMeterBillResponse; providerName: string }) {
  return (
    <Card className="max-w-3xl print:border-0 print:shadow-none">
      <CardContent className="space-y-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <h2 className="text-lg font-semibold">{providerName}</h2>
            <p className="text-muted-foreground text-sm">Electricity bill for {formatMonth(bill.billingMonth)}</p>
          </div>
          <div className="sm:text-right">
            <p className="text-2xl font-semibold">{formatMoney(bill.totalAmount)}</p>
            <p className="text-sm">Due on {formatDate(bill.dueDate)}</p>
          </div>
        </div>
        <Details>
          <Detail label="Customer">{bill.customerName}</Detail>
          <Detail label="Email">{bill.customerEmail}</Detail>
          <Detail label="Bill number">{bill.billNumber}</Detail>
          <Detail label="Created on">{formatDate(bill.generatedAt)}</Detail>
          <Detail label="Meter">{bill.meterNumber} ({bill.meterType})</Detail>
          <Detail label="Status"><StatusBadge status={bill.billStatus} /></Detail>
        </Details>
        <BillTable title="Your consumption">
          <Line label="Current reading" value={formatUnits(bill.currentReading)} />
          <Line label="Previous reading" value={formatUnits(bill.previousReading)} />
          <Line label="Units used" note="Current reading minus previous reading" value={formatUnits(bill.unitsConsumed)} isTotal />
        </BillTable>
        <BillTable title="Your charges">
          <Line label="Energy charge" note={`${formatUnits(bill.unitsConsumed)} at ${formatRate(bill.ratePerUnit)}`} value={formatMoney(bill.amount)} />
          <Line label="Tax" note={bill.taxPercent === null ? undefined : `${bill.taxPercent}% of the energy charge`} value={formatMoney(bill.tax)} />
          <Line label="Fixed charge" note="The same every month, also without consumption" value={formatMoney(bill.fixedCharge)} />
          <Line label="Total amount" value={formatMoney(bill.totalAmount)} isTotal />
        </BillTable>
      </CardContent>
    </Card>
  )
}

function BillTable({ title, children }: { title: string; children: ReactNode }) {
  return (
    <table className="w-full text-sm">
      <caption className="mb-2 text-left font-semibold">{title}</caption>
      <tbody>{children}</tbody>
    </table>
  )
}

function Line({ label, note, value, isTotal }: { label: string; note?: string; value: string; isTotal?: boolean }) {
  return (
    <tr className={isTotal ? "border-t-2 font-semibold" : "border-t"}>
      <th scope="row" className="py-2 pr-4 text-left font-[inherit]">
        {label}
        {note && <span className="text-muted-foreground block text-xs font-normal">{note}</span>}
      </th>
      <td className="py-2 text-right whitespace-nowrap tabular-nums">{value}</td>
    </tr>
  )
}
