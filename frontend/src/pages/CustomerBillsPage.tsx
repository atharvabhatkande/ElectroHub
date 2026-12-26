import { useSearchParams } from "react-router"
import { PageHeader } from "@/components/PageHeader"
import { BillList } from "@/features/bills/BillList"
import { BillPage } from "@/features/bills/BillPage"
import { useOwnMeters } from "@/features/meters/useOwnMeters"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import type { ProviderResponse } from "@/types/api"

/** Customer: the own bills. ?bill=5 shows one bill, ?meter=... starts with the bills of one meter. */
export default function CustomerBillsPage() {
  const choice = useChosenProvider()
  const [searchParams, setSearchParams] = useSearchParams()
  const { provider } = choice
  const billId = searchParams.get("bill")

  if (provider && billId) {
    const { tenantId, providerName } = provider
    return <BillPage url="/platform/customer/bills" billId={billId} tenantId={tenantId} providerName={providerName} onBack={() => setSearchParams({ provider: tenantId })} />
  }
  return (
    <>
      <PageHeader title="My bills" description="Your electricity bills. Every bill is also sent to you by email." />
      <ProviderChoice choice={choice} />
      {provider && (
        <BillsOfProvider
          key={provider.tenantId} provider={provider} startMeterNo={searchParams.get("meter") ?? undefined}
          onOpen={(id) => setSearchParams({ provider: provider.tenantId, bill: String(id) })}
        />
      )}
    </>
  )
}

function BillsOfProvider({ provider, startMeterNo, onOpen }: { provider: ProviderResponse; startMeterNo?: string; onOpen: (billId: number) => void }) {
  const meters = useOwnMeters(provider.tenantId)
  return (
    <BillList
      url="/platform/customer/bills" params={{ tenantId: provider.tenantId }} isCustomer startMeterNo={startMeterNo} onOpen={onOpen}
      ownMeters={meters.data?.map(({ meterNo }) => meterNo) ?? []} emptyText="Your first bill is created after the first monthly reading of your meter."
    />
  )
}
