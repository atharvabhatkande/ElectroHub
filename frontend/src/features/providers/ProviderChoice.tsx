import { useCurrentUser } from "@/auth/AuthContext"
import { EmptyState, ErrorState } from "@/components/States"
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select"
import { Skeleton } from "@/components/ui/skeleton"
import type { useChosenProvider } from "@/features/providers/useChosenProvider"

/** Select box above the pages that work with one provider. As long as nothing is chosen, it also explains what to do. */
export function ProviderChoice({ choice }: { choice: ReturnType<typeof useChosenProvider> }) {
  const isCustomer = useCurrentUser().role === "CUSTOMER"
  const { providers, provider, error, refetch, chooseProvider } = choice
  if (error) return <ErrorState error={error} onRetry={() => void refetch()} />
  if (!providers) return <Skeleton className="mb-4 h-9 w-64" />
  if (providers.length === 0) return <EmptyState title="No active provider" text={isCustomer ? "The service company has not registered you with a provider yet." : "There is no provider that you can work with yet."} />
  return (
    <>
      <div className="mb-4">
        <NativeSelect aria-label="Provider" value={provider?.tenantId ?? ""} onChange={(event) => chooseProvider(event.target.value)}>
          <NativeSelectOption value="">Choose a provider</NativeSelectOption>
          {providers.map(({ tenantId, providerName }) => <NativeSelectOption key={tenantId} value={tenantId}>{providerName}</NativeSelectOption>)}
        </NativeSelect>
      </div>
      {!provider && <EmptyState title="Choose a provider" text={isCustomer ? "Every provider has its own meters, bills and complaints." : "Every provider has its own customers, locations and meter types."} />}
    </>
  )
}
