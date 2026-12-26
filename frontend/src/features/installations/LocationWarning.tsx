import { Message } from "@/components/Message"
import { useProviderPlaces } from "@/features/customers/useMeterOffers"
import { findUnknownAreas } from "@/features/installations/locationMatch"
import { useAreas, type City } from "@/features/locations/useLocations"
import type { ProviderResponse } from "@/types/api"

/** The backend connects both sides by the names of the places. A city head may read both lists, so different names can be shown here. */
export function LocationWarning({ city, provider }: { city: City; provider: ProviderResponse }) {
  const ownAreas = useAreas()
  const places = useProviderPlaces(provider.tenantId)
  if (!ownAreas.data || !places.data) return null

  const { hasCity, unknownAreas } = findUnknownAreas(city, ownAreas.data, places.data)
  if (hasCity && unknownAreas.length === 0) return null
  return (
    <div className="mb-4">
      <Message type="info">
        {hasCity
          ? `${provider.providerName} has areas in ${city.cityName} that are missing in your list: ${unknownAreas.join(", ")}. You can send a technician there only after an area with exactly this name exists on the locations page.`
          : `${provider.providerName} has no area in ${city.cityName} (${city.districtName}, ${city.stateName}), or writes one of these names differently. Its customers there do not appear here.`}
      </Message>
    </div>
  )
}
