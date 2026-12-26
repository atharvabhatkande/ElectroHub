import { useState } from "react"
import { Link } from "react-router"
import { FilterBar, SearchInput } from "@/components/Filters"
import { PageHeader } from "@/components/PageHeader"
import { EmptyState, ErrorState } from "@/components/States"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select"
import { Skeleton } from "@/components/ui/skeleton"
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table"
import { useMeterOffers } from "@/features/customers/useMeterOffers"
import { useActiveProviders } from "@/features/providers/useChosenProvider"
import { useApiQuery } from "@/hooks/useApiQuery"
import { formatMoney, formatRate } from "@/lib/format"
import type { Page, ProviderResponse, TenantLocationResponse } from "@/types/api"

const MAX_PROVIDERS = 3

/** Rates and areas of up to three providers side by side. It shows facts and gives no recommendation. */
export default function CompareProvidersPage() {
  const { providers, error, refetch } = useActiveProviders()
  // undefined: nobody has chosen yet, so show the first ones
  const [chosenIds, setChosenIds] = useState<string[]>()
  const [area, setArea] = useState("")
  const shown = chosenIds ? providers?.filter(({ tenantId }) => chosenIds.includes(tenantId)) : providers?.slice(0, MAX_PROVIDERS)
  const others = providers?.filter((provider) => !shown?.includes(provider))
  const shownIds = shown?.map(({ tenantId }) => tenantId) ?? []

  return (
    <>
      <PageHeader title="Compare providers" description="Meter types with rates, and where each provider delivers. The rates come from the providers." />
      {error ? (
        <ErrorState error={error} onRetry={() => void refetch()} />
      ) : !providers ? (
        <Skeleton className="h-64" />
      ) : providers.length === 0 ? (
        <EmptyState title="No active provider" />
      ) : (
        <>
          <FilterBar>
            <SearchInput label="Area, city or pincode" onSearch={setArea} />
            {!!others?.length && (
              <NativeSelect
                aria-label="Add a provider" value="" disabled={shownIds.length >= MAX_PROVIDERS}
                onChange={(event) => setChosenIds([...shownIds, event.target.value])}
              >
                <NativeSelectOption value="">{shownIds.length >= MAX_PROVIDERS ? "Remove one to add another" : "Add a provider"}</NativeSelectOption>
                {others.map(({ tenantId, providerName }) => <NativeSelectOption key={tenantId} value={tenantId}>{providerName}</NativeSelectOption>)}
              </NativeSelect>
            )}
          </FilterBar>
          <div className="grid grid-cols-1 items-start gap-4 xl:grid-cols-2">
            {shown?.map((provider) => (
              <ProviderCard
                key={provider.tenantId} provider={provider} area={area}
                onRemove={() => setChosenIds(shownIds.filter((id) => id !== provider.tenantId))}
              />
            ))}
          </div>
        </>
      )}
    </>
  )
}

function ProviderCard({ provider, area, onRemove }: { provider: ProviderResponse; area: string; onRemove: () => void }) {
  const { tenantId, providerName } = provider
  const offers = useMeterOffers(tenantId)
  const places = useApiQuery<Page<TenantLocationResponse>>("/platform/crm/tenant/locations", { tenantId, search: area || undefined, page: 0, size: 5 })
  const moreAreas = (places.data?.totalElements ?? 0) - (places.data?.data.length ?? 0)

  return (
    <Card role="region" aria-label={providerName}>
      <CardHeader><CardTitle>{providerName}</CardTitle></CardHeader>
      <CardContent className="space-y-4">
        {offers.error ? (
          <ErrorState error={offers.error} onRetry={() => void offers.refetch()} />
        ) : !offers.data ? (
          <Skeleton className="h-24" />
        ) : offers.data.length === 0 ? (
          <p className="text-muted-foreground text-sm">This provider has no meter types yet.</p>
        ) : (
          <Table>
            <TableHeader><TableRow><TableHead>Meter type</TableHead><TableHead>Rate</TableHead><TableHead>Fixed charge per bill</TableHead></TableRow></TableHeader>
            <TableBody>
              {offers.data.map((offer) => (
                <TableRow key={offer.meterTypeId}>
                  <TableCell className="whitespace-normal">
                    <span className="font-medium">{offer.meterName}</span>
                    <span className="text-muted-foreground block text-xs">{offer.description}</span>
                  </TableCell>
                  <TableCell className="tabular-nums">{formatRate(offer.ratePerUnit)}</TableCell>
                  <TableCell className="tabular-nums">{formatMoney(offer.fixedCharge)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
        <div className="text-sm">
          <p className="font-medium">{area ? `Areas for “${area}”` : "Areas"}</p>
          {places.error ? (
            <p className="text-destructive">The areas could not be loaded.</p>
          ) : (
            <p className="text-muted-foreground">
              {places.data?.data.map((place) => `${place.areaName}, ${place.cityName} (${place.pincode})`).join("; ") || (places.data ? "This provider does not deliver there." : "Loading")}
              {moreAreas > 0 && ` and ${moreAreas} more`}
            </p>
          )}
        </div>
        <div className="flex gap-2">
          <Button asChild size="sm"><Link to={`/customers?provider=${tenantId}`}>Customers of this provider</Link></Button>
          <Button size="sm" variant="ghost" aria-label={`Remove ${providerName}`} onClick={onRemove}>Remove</Button>
        </div>
      </CardContent>
    </Card>
  )
}
