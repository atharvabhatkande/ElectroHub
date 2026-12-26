import { useSearchParams } from "react-router"
import { useCurrentUser } from "@/auth/AuthContext"
import { useProviders } from "@/features/providers/useProviders"
import { useAllPages } from "@/hooks/useApiQuery"
import type { ProviderResponse } from "@/types/api"

/** Active providers that the user may work with. Sales only see the own ones, the others all. */
export function useActiveProviders() {
  const isSales = useCurrentUser().role === "SALES"
  const ownProviders = useProviders(isSales)
  const allProviders = useAllPages<ProviderResponse>("/platform/providers", {}, !isSales)
  const { data, error, refetch } = isSales ? { ...ownProviders, data: ownProviders.data?.filter((provider) => provider.active) } : allProviders
  const providers: ProviderResponse[] | undefined = data?.toSorted((a, b) => a.providerName.localeCompare(b.providerName))
  return { providers, error, refetch }
}

/**
 * Customers and installations always belong to one provider. The choice is in the address (?provider=...), so it survives a reload.
 * If there is only one provider, it is chosen automatically. With "useFirst" (dashboards) the first one is chosen at the beginning.
 */
export function useChosenProvider({ useFirst = false } = {}) {
  const [searchParams, setSearchParams] = useSearchParams()
  const { providers, error, refetch } = useActiveProviders()
  const wantedId = searchParams.get("provider") || (useFirst || providers?.length === 1 ? providers?.at(0)?.tenantId : undefined)
  const provider = providers?.find(({ tenantId }) => tenantId === wantedId)
  return { providers, provider, error, refetch, chooseProvider: (tenantId: string) => setSearchParams(tenantId ? { provider: tenantId } : {}) }
}
