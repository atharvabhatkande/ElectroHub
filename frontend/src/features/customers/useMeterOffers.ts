import { useAllPages } from "@/hooks/useApiQuery"
import type { CrmMeterDetailsResponse, TenantLocationResponse } from "@/types/api"

/** Meter types of a provider with their rates, the lowest rate first */
export function useMeterOffers(tenantId: string) {
  const query = useAllPages<CrmMeterDetailsResponse>("/platform/crm/tenant/meter-details", { tenantId })
  return { ...query, data: query.data?.toSorted((a, b) => a.ratePerUnit - b.ratePerUnit) }
}

/** Areas where a provider delivers electricity, each with state, district and city. The IDs are the ones of this provider. */
export function useProviderPlaces(tenantId: string) {
  return useAllPages<TenantLocationResponse>("/platform/crm/tenant/locations", { tenantId })
}
