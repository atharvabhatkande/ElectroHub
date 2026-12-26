import { useState } from "react"
import { PageHeader } from "@/components/PageHeader"
import { ErrorState } from "@/components/States"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import { CustomerDetails } from "@/features/customers/CustomerDetails"
import { EditCustomerDialog } from "@/features/customers/EditCustomerDialog"
import { RequestConnectionDialog } from "@/features/customers/RequestConnectionDialog"
import { useApiQuery } from "@/hooks/useApiQuery"
import type { CustomerAddressResponse, CustomerDetailsResponse, ProviderResponse } from "@/types/api"

/** One customer, with the actions of the service company */
export function CrmCustomer({ provider, customerId, onBack }: { provider: ProviderResponse; customerId: string; onBack: () => void }) {
  const { tenantId, providerName } = provider
  const { data: customer, error, refetch } = useApiQuery<CustomerDetailsResponse>(`/platform/crm/customer/${customerId}`, { tenantId })
  const [isEditing, setIsEditing] = useState(false)
  const [address, setAddress] = useState<CustomerAddressResponse>()

  return (
    <>
      <PageHeader
        title={customer?.customerName ?? "Customer"} description={`Customer of ${providerName}`}
        actions={
          <>
            <Button variant="outline" onClick={onBack}>All customers</Button>
            {customer && <Button onClick={() => setIsEditing(true)}>Change contact data</Button>}
          </>
        }
      />
      {error ? (
        <ErrorState error={error} onRetry={() => void refetch()} />
      ) : !customer ? (
        <Skeleton className="h-64" />
      ) : (
        <>
          <CustomerDetails customer={customer} renderNoConnection={(other) => <Button onClick={() => setAddress(other)}>Request a meter</Button>} />
          {isEditing && <EditCustomerDialog customer={customer} tenantId={tenantId} onClose={() => setIsEditing(false)} />}
          {address && <RequestConnectionDialog customer={customer} address={address} tenantId={tenantId} onClose={() => setAddress(undefined)} />}
        </>
      )}
    </>
  )
}
