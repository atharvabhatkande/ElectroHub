import { Link } from "react-router"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { MonthChart } from "@/features/dashboard/Charts"
import { CountCard, NumberCard } from "@/features/dashboard/CountCard"
import { DashboardCard, LinkList, NumberGrid } from "@/features/dashboard/DashboardParts"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import { useApiQuery, useTotals } from "@/hooks/useApiQuery"
import { formatDate, formatMoney, formatMonth, formatUnits } from "@/lib/format"
import type { ComplaintResponse, CustomerMeterBillResponse, Page } from "@/types/api"

export function CustomerOverview() {
  const choice = useChosenProvider({ useFirst: true })
  return (
    <section aria-label="My electricity">
      <ProviderChoice choice={choice} />
      {choice.provider && <ProviderOfCustomer key={choice.provider.tenantId} tenantId={choice.provider.tenantId} />}
    </section>
  )
}

function ProviderOfCustomer({ tenantId }: { tenantId: string }) {
  const search = `?provider=${tenantId}`
  const complaintTotals = useTotals("/platform/customer/complaints", [{ tenantId }, { tenantId, status: "RESOLVED" }])
  const complaints = useApiQuery<Page<ComplaintResponse>>("/platform/customer/complaints", { tenantId, page: 0, size: 3 })
  const bills = useApiQuery<Page<CustomerMeterBillResponse>>("/platform/customer/bills", { tenantId, page: 0, size: 1, name: "id", sortDirection: "desc" })
  const [all, resolved] = complaintTotals.totals ?? []
  const latestBill = bills.data?.data.at(0)
  return (
    <div className="space-y-6">
      <NumberGrid>
        <CountCard count={{ label: "Installed meters", path: `/customer/meters${search}`, url: "/platform/customer/meters", params: { tenantId } }} />
        <CountCard count={{ label: "Bills", path: `/customer/bills${search}`, url: "/platform/customer/bills", params: { tenantId } }} />
        <NumberCard label="Open complaints" path={`/customer/complaints${search}`} value={all === undefined ? undefined : all - resolved} error={complaintTotals.error} />
      </NumberGrid>
      <div className="grid items-start gap-6 lg:grid-cols-2">
        <DashboardCard title="Latest bill" error={bills.error} onRetry={() => void bills.refetch()} isLoading={!bills.data} emptyText={!latestBill && "Your first bill is created after the first monthly reading."}>
          {latestBill && (
            <>
              <p className="text-3xl font-semibold tabular-nums">{formatMoney(latestBill.totalAmount)}</p>
              <p className="mt-1 text-sm">{formatMonth(latestBill.billingMonth)}, {formatUnits(latestBill.unitsConsumed)}, due on {formatDate(latestBill.dueDate)}</p>
              <p className="text-muted-foreground mt-1 mb-4 text-sm">Meter {latestBill.meterNumber}</p>
              <Button variant="outline" size="sm" asChild><Link to={`/customer/bills${search}&bill=${latestBill.billId}`}>Open the bill</Link></Button>
            </>
          )}
        </DashboardCard>
        <DashboardCard
          title="Latest complaints" error={complaints.error} onRetry={() => void complaints.refetch()} isLoading={!complaints.data}
          emptyText={complaints.data?.totalElements === 0 && "You have not reported a problem."}
        >
          <LinkList
            items={(complaints.data?.data ?? []).map(({ complaintId, description, createdAt, status }) => ({
              id: complaintId, path: `/customer/complaints${search}&complaint=${complaintId}`, title: description, text: formatDate(createdAt), status: <StatusBadge status={status} />,
            }))}
          />
        </DashboardCard>
        {latestBill && <BillHistory tenantId={tenantId} meterNo={latestBill.meterNumber} />}
      </div>
    </div>
  )
}

/** Units and amounts of the last six bills of one meter. Every number comes from a saved bill, nothing is calculated. */
function BillHistory({ tenantId, meterNo }: { tenantId: string; meterNo: string }) {
  const { data, error, refetch } = useApiQuery<Page<CustomerMeterBillResponse>>("/platform/customer/bills", { tenantId, meterNo, page: 0, size: 6, name: "id", sortDirection: "desc" })
  const bills = data?.data.toReversed() ?? []
  const state = { description: `Meter ${meterNo}, last six bills`, error, onRetry: () => void refetch(), isLoading: !data }
  return (
    <>
      <DashboardCard title="Used electricity (kWh)" {...state}>
        <MonthChart label="Used electricity" months={bills.map((bill) => ({ month: bill.billingMonth, value: bill.unitsConsumed, text: bill.unitsConsumed.toLocaleString("en-IN") }))} />
      </DashboardCard>
      <DashboardCard title="Bill amounts (₹, rounded)" {...state}>
        <MonthChart label="Bill amounts" months={bills.map((bill) => ({ month: bill.billingMonth, value: bill.totalAmount, text: bill.totalAmount.toLocaleString("en-IN", { maximumFractionDigits: 0 }) }))} />
      </DashboardCard>
    </>
  )
}
