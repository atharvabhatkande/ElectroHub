import { useLocation, useSearchParams } from "react-router"
import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { BillList } from "@/features/bills/BillList"
import { BillPage } from "@/features/bills/BillPage"
import { SendBillAgain } from "@/features/bills/SendBillAgain"
import { AreaChoice } from "@/features/meters/AreaChoice"
import { useBillerArea } from "@/features/meters/useBillerArea"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"

/** Biller: bills of an own area. ?bill=5 shows one bill, ?meter=... starts with the bills of one meter. */
export default function BillsPage() {
  const providerChoice = useChosenProvider()
  const areaChoice = useBillerArea()
  const [searchParams, setSearchParams] = useSearchParams()
  // Set by "Create bill" on the meter page
  const message = (useLocation().state as { message?: string } | null)?.message
  const { provider } = providerChoice
  const { areaName } = areaChoice
  const billId = searchParams.get("bill")

  if (provider && areaName && billId) {
    const { tenantId, providerName } = provider
    return (
      <BillPage
        url="/platform/biller/bills" billId={billId} tenantId={tenantId} providerName={providerName}
        onBack={() => setSearchParams({ provider: tenantId, area: areaName })} actions={<SendBillAgain billId={billId} tenantId={tenantId} />}
      >
        {message && <div className="mb-4 max-w-3xl"><Message type="info">{message}</Message></div>}
      </BillPage>
    )
  }
  return (
    <>
      <PageHeader title="Bills" description="Electricity bills of your areas" />
      <ProviderChoice choice={providerChoice} />
      {provider && <AreaChoice choice={areaChoice} />}
      {provider && areaName && (
        <BillList
          key={provider.tenantId + areaName} url="/platform/biller/bills" params={{ tenantId: provider.tenantId, areaName }}
          startMeterNo={searchParams.get("meter") ?? undefined}
          onOpen={(id) => setSearchParams({ provider: provider.tenantId, area: areaName, bill: String(id) })}
          emptyText="You create bills on the page “Meters and readings”."
        />
      )}
    </>
  )
}
