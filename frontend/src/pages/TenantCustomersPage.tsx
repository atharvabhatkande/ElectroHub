import { Link, useSearchParams } from "react-router"
import { PageHeader } from "@/components/PageHeader"
import { ErrorState } from "@/components/States"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import { CustomerDetails } from "@/features/customers/CustomerDetails"
import { CustomerList } from "@/features/customers/CustomerList"
import { useTenantAreas } from "@/features/tenantLocations/useTenantLocations"
import { useApiQuery } from "@/hooks/useApiQuery"
import type { CustomerDetailsResponse } from "@/types/api"

/** Customers of the own provider, read only. The service company registers and changes them. */
export default function TenantCustomersPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const areas = useTenantAreas()
  const customerId = searchParams.get("customer")
  if (customerId) return <TenantCustomer customerId={customerId} onBack={() => setSearchParams({})} />
  return (
    <>
      <PageHeader title="Customers" description="Customers of your organisation. The service company registers and changes them." />
      <CustomerList
        url="/tenant/customer" places={areas.data} onOpen={(id) => setSearchParams({ customer: String(id) })}
        emptyText="The service company has not registered a matching customer yet."
      />
    </>
  )
}

function TenantCustomer({ customerId, onBack }: { customerId: string; onBack: () => void }) {
  const { data: customer, error, refetch } = useApiQuery<CustomerDetailsResponse>(`/tenant/customer/${customerId}`)
  return (
    <>
      <PageHeader
        title={customer?.customerName ?? "Customer"}
        actions={
          <>
            <Button variant="outline" onClick={onBack}>All customers</Button>
            <Button variant="outline" asChild><Link to={`/provider/bills?customer=${encodeURIComponent(customerId)}`}>Bills</Link></Button>
            <Button variant="outline" asChild><Link to={`/provider/complaints?customer=${encodeURIComponent(customerId)}`}>Complaints</Link></Button>
          </>
        }
      />
      {error ? <ErrorState error={error} onRetry={() => void refetch()} /> : customer ? <CustomerDetails customer={customer} /> : <Skeleton className="h-64" />}
    </>
  )
}
