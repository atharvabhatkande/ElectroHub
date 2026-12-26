import { useSearchParams } from "react-router"
import { PageHeader } from "@/components/PageHeader"
import { AreaChoice } from "@/features/meters/AreaChoice"
import { MeterList } from "@/features/meters/MeterList"
import { MeterView } from "@/features/meters/MeterView"
import { useBillerArea } from "@/features/meters/useBillerArea"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"

/** Biller: meters of an own area. ?provider=...&area=...&meter=... shows one meter with its readings. */
export default function MetersPage() {
  const providerChoice = useChosenProvider()
  const areaChoice = useBillerArea()
  const [searchParams, setSearchParams] = useSearchParams()
  const tenantId = providerChoice.provider?.tenantId
  const { areaName } = areaChoice
  const meterNo = searchParams.get("meter")

  if (tenantId && areaName && meterNo) {
    return <MeterView key={meterNo} tenantId={tenantId} areaName={areaName} meterNo={meterNo} onBack={() => setSearchParams({ provider: tenantId, area: areaName })} />
  }
  return (
    <>
      <PageHeader title="Meters and readings" description="Open a meter to enter its reading, add photos and create the bill" />
      <ProviderChoice choice={providerChoice} />
      {tenantId && <AreaChoice choice={areaChoice} />}
      {tenantId && areaName && (
        <MeterList key={tenantId + areaName} tenantId={tenantId} areaName={areaName} onOpen={(meter) => setSearchParams({ provider: tenantId, area: areaName, meter })} />
      )}
    </>
  )
}
