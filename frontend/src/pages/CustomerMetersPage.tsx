import { Link } from "react-router"
import type { Column } from "@/components/DataTable"
import { LocalTable } from "@/components/LocalTable"
import { PageHeader } from "@/components/PageHeader"
import { ErrorState } from "@/components/States"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import { CustomerDetails } from "@/features/customers/CustomerDetails"
import { useOwnMeters } from "@/features/meters/useOwnMeters"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import { useApiQuery } from "@/hooks/useApiQuery"
import { formatDate, formatUnits } from "@/lib/format"
import type { CustomerDetailsResponse, CustomerMeterResponse, ProviderResponse } from "@/types/api"

/** Customer: the own meters, and what the provider has saved about the own addresses and connections */
export default function CustomerMetersPage() {
  const choice = useChosenProvider()
  return (
    <>
      <PageHeader title="My meters" description="Your installed meters and your data at the provider" />
      <ProviderChoice choice={choice} />
      {choice.provider && <MetersOfProvider key={choice.provider.tenantId} provider={choice.provider} />}
    </>
  )
}

function MetersOfProvider({ provider: { tenantId, providerName } }: { provider: ProviderResponse }) {
  const { data, error, refetch } = useOwnMeters(tenantId)
  const profile = useApiQuery<CustomerDetailsResponse>("/platform/customer/profile", { tenantId })

  const columns: Column<CustomerMeterResponse>[] = [
    { header: "Meter number", cell: (meter) => <span className="font-medium">{meter.meterNo}</span> },
    {
      header: "Actions",
      cell: ({ meterNo }) => (
        <Button size="sm" variant="outline" asChild>
          <Link to={`/customer/bills?${new URLSearchParams({ provider: tenantId, meter: meterNo })}`} aria-label={`Bills of meter ${meterNo}`}>Bills</Link>
        </Button>
      ),
    },
    { header: "Status", cell: (meter) => <StatusBadge status={meter.meterStatus} /> },
    {
      header: "Meter type", className: "min-w-40 whitespace-normal",
      cell: (meter) => <>{meter.meterType}<span className="text-muted-foreground block text-xs">{meter.meterDescription}</span></>,
    },
    { header: "Area", cell: (meter) => meter.customerArea },
    { header: "Installed", cell: (meter) => formatDate(meter.installationDate) },
    { header: "Initial reading", cell: (meter) => formatUnits(meter.initialReading) },
  ]

  return (
    <div className="space-y-8">
      <LocalTable
        columns={columns} rows={data} getRowId={(meter) => meter.customerMeterId} error={error} onRetry={() => void refetch()}
        emptyTitle="No meter is installed yet" emptyText="A technician installs your meter after the service company has requested it. The state is shown below."
      />
      <section aria-labelledby="data" className="space-y-3">
        <h2 id="data" className="font-semibold">Your data at {providerName}</h2>
        {profile.error ? (
          <ErrorState error={profile.error} onRetry={() => void profile.refetch()} />
        ) : profile.data ? (
          <CustomerDetails customer={profile.data} />
        ) : (
          <Skeleton className="h-48" />
        )}
      </section>
    </div>
  )
}
