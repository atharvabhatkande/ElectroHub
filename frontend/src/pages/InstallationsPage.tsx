import { useState } from "react"
import { useCurrentUser } from "@/auth/AuthContext"
import { PageHeader } from "@/components/PageHeader"
import { EmptyState, ErrorState } from "@/components/States"
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select"
import { Skeleton } from "@/components/ui/skeleton"
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs"
import { AssignedTab } from "@/features/installations/AssignedTab"
import { LocationWarning } from "@/features/installations/LocationWarning"
import { RequestsTab } from "@/features/installations/RequestsTab"
import { useCities } from "@/features/locations/useLocations"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"

/** City head: send technicians to requested meters. For one provider and one own city at a time, because the backend needs both. */
export default function InstallationsPage() {
  const user = useCurrentUser()
  const choice = useChosenProvider()
  const cities = useCities()
  const [cityId, setCityId] = useState<number>()

  const ownCities = cities.data?.filter((city) => city.cityHeadEmail === user.email)
  const city = ownCities?.find((other) => other.cityId === cityId) ?? ownCities?.[0]
  const tenantId = choice.provider?.tenantId

  return (
    <>
      <PageHeader title="Installations" description="Send technicians to customers who need a meter" />
      <ProviderChoice choice={choice} />
      {!tenantId ? null : cities.error ? (
        <ErrorState error={cities.error} onRetry={() => void cities.refetch()} />
      ) : !ownCities ? (
        <Skeleton className="h-64" />
      ) : !city ? (
        <EmptyState title="No city is assigned to you yet" text="The head of your district assigns cities." />
      ) : (
        <Tabs key={tenantId} defaultValue="requests">
          <TabsList className="mb-3">
            <TabsTrigger value="requests">Requests</TabsTrigger>
            <TabsTrigger value="assigned">Assigned by me</TabsTrigger>
          </TabsList>
          <TabsContent value="requests">
            {ownCities.length > 1 && (
              <div className="mb-4">
                <NativeSelect aria-label="City" value={city.cityId} onChange={(event) => setCityId(Number(event.target.value))}>
                  {ownCities.map((other) => <NativeSelectOption key={other.cityId} value={other.cityId}>{other.cityName} ({other.districtName})</NativeSelectOption>)}
                </NativeSelect>
              </div>
            )}
            <LocationWarning city={city} provider={choice.provider!} />
            <RequestsTab key={city.cityId} city={city} tenantId={tenantId} />
          </TabsContent>
          <TabsContent value="assigned"><AssignedTab tenantId={tenantId} /></TabsContent>
        </Tabs>
      )}
    </>
  )
}
