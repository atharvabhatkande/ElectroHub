import { useCurrentUser } from "@/auth/AuthContext"
import { StatusBadge } from "@/components/StatusBadge"
import { BillsByMonth } from "@/features/dashboard/BillsByMonth"
import { CountCard, NumberCard } from "@/features/dashboard/CountCard"
import { DashboardCard, LinkList, NumberGrid } from "@/features/dashboard/DashboardParts"
import { AreaChoice } from "@/features/meters/AreaChoice"
import { useBillerArea } from "@/features/meters/useBillerArea"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import { useAllPages } from "@/hooks/useApiQuery"
import { formatMonth } from "@/lib/format"
import type { MeterReadingResponseForBiller } from "@/types/api"

export function BillerOverview() {
  const choice = useChosenProvider({ useFirst: true })
  const areaChoice = useBillerArea()
  const tenantId = choice.provider?.tenantId
  const { areaName } = areaChoice
  return (
    <section aria-label="Meters and bills">
      <ProviderChoice choice={choice} />
      {tenantId && <AreaChoice choice={areaChoice} />}
      {tenantId && areaName && <AreaNumbers key={tenantId + areaName} tenantId={tenantId} areaName={areaName} />}
    </section>
  )
}

function AreaNumbers({ tenantId, areaName }: { tenantId: string; areaName: string }) {
  const user = useCurrentUser()
  const readings = useAllPages<MeterReadingResponseForBiller>(`/platform/biller/meter/meter-readings/biller/${user.id}`, { tenantId, areaName })
  const notBilled = readings.data?.filter(({ billed }) => !billed)
  const search = `?${new URLSearchParams({ provider: tenantId, area: areaName })}`
  return (
    <div className="space-y-6">
      <NumberGrid>
        <CountCard count={{ label: "Meters in this area", path: `/meters${search}`, url: "/platform/biller", params: { tenantId, areaName } }} />
        <NumberCard label="My readings" path={`/meters${search}`} value={readings.data?.length} error={readings.error} />
        <NumberCard label="My readings without a bill" path={`/meters${search}`} value={notBilled?.length} error={readings.error} />
        <CountCard count={{ label: "Bills in this area", path: `/bills${search}`, url: "/platform/biller/bills", params: { tenantId, areaName } }} />
      </NumberGrid>
      <div className="grid items-start gap-6 lg:grid-cols-2">
        <BillsByMonth url="/platform/biller/bills" params={{ tenantId, areaName }} description={`${areaName}, last six months`} />
        <DashboardCard
          title="Waiting for a bill" description="Readings you entered. Some may still need photos." error={readings.error} onRetry={() => void readings.refetch()}
          isLoading={!notBilled} emptyText={notBilled?.length === 0 && "All your readings have a bill."}
        >
          <LinkList
            items={(notBilled ?? []).slice(0, 5).map(({ meterReadingId, meterNo, customerName, billingMonth }) => ({
              id: meterReadingId, path: `/meters${search}&meter=${meterNo}`, title: customerName, text: `${meterNo}, ${formatMonth(billingMonth)}`, status: <StatusBadge status="NOT_BILLED" />,
            }))}
          />
        </DashboardCard>
      </div>
    </div>
  )
}
