import { useAllPages } from "@/hooks/useApiQuery"
import type { TenantResponse } from "@/types/api"

/** The providers that the user manages: all for Management, the own ones for Sales. Other roles get 403. */
export function useProviders(isEnabled = true) {
  return useAllPages<TenantResponse>("/platform/tenant/page/{page}", { name: "providerName", sortDirection: "asc" }, isEnabled)
}

/** Lists that show the name or status of a provider */
export const PROVIDER_URLS = ["/platform/tenant/", "/platform/providers", "/platform/portfolio", "/platform/tenant-billing", "/platform/invite"]

export function toProviderOptions(providers: TenantResponse[] | undefined) {
  return providers?.map(({ tenantId, providerName, active }) => ({ value: tenantId, label: active ? providerName : `${providerName} (inactive)` }))
}
