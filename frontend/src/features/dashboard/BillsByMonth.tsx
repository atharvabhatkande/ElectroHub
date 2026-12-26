import type { Params } from "@/api/client"
import { MonthChart } from "@/features/dashboard/Charts"
import { DashboardCard } from "@/features/dashboard/DashboardParts"
import { useTotals } from "@/hooks/useApiQuery"
import { getLastMonths } from "@/lib/format"

const MONTHS = getLastMonths(6).toReversed()

/** How many bills exist for each of the last six months */
export function BillsByMonth({ url, params, description }: { url: "/tenant/bill" | "/platform/biller/bills"; params?: Params; description: string }) {
  const { totals, error, refetch } = useTotals(url, MONTHS.map((month) => ({ ...params, month })))
  return (
    <DashboardCard title="Bills by month" description={description} error={error} onRetry={refetch} isLoading={!totals} emptyText={totals?.every((total) => total === 0) && "No bills in the last six months."}>
      <MonthChart label="Bills by month" months={MONTHS.map((month, index) => ({ month, value: totals?.[index] ?? 0, text: String(totals?.[index]) }))} />
    </DashboardCard>
  )
}
