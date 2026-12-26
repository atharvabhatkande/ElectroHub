import { useState } from "react"
import { useSearchParams } from "react-router"
import { PageHeader } from "@/components/PageHeader"
import { Button } from "@/components/ui/button"
import { CrmCustomer } from "@/features/customers/CrmCustomer"
import { CustomerList } from "@/features/customers/CustomerList"
import { RegisterCustomerDialog } from "@/features/customers/RegisterCustomerDialog"
import { useProviderPlaces } from "@/features/customers/useMeterOffers"
import { InviteDialog } from "@/features/invitations/InviteDialog"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import type { ProviderResponse } from "@/types/api"

/** Customers of the service company, for one provider at a time. ?provider=...&customer=5 shows one customer. */
export default function CrmCustomersPage() {
  const choice = useChosenProvider()
  const { provider } = choice
  const [searchParams, setSearchParams] = useSearchParams()
  const [isInviting, setIsInviting] = useState(false)
  const customerId = searchParams.get("customer")

  if (provider && customerId) {
    return <CrmCustomer key={customerId} provider={provider} customerId={customerId} onBack={() => setSearchParams({ provider: provider.tenantId })} />
  }
  return (
    <>
      <PageHeader
        title="Customers" description="Invite a person, register them with a provider, then request a meter"
        actions={<Button variant="outline" onClick={() => setIsInviting(true)}>Invite customer</Button>}
      />
      <ProviderChoice choice={choice} />
      {provider && (
        // The key starts again with empty filters for another provider: its cities and areas have other IDs
        <CustomersOfProvider
          key={provider.tenantId} provider={provider} onOpen={(id) => setSearchParams({ provider: provider.tenantId, customer: String(id) })}
        />
      )}
      {isInviting && <InviteDialog onlyRole="CUSTOMER" onClose={() => setIsInviting(false)} />}
    </>
  )
}

function CustomersOfProvider({ provider, onOpen }: { provider: ProviderResponse; onOpen: (customerId: number) => void }) {
  const places = useProviderPlaces(provider.tenantId)
  const [isRegistering, setIsRegistering] = useState(false)
  return (
    <>
      <div className="mb-4"><Button onClick={() => setIsRegistering(true)}>Register customer</Button></div>
      <CustomerList
        url="/platform/crm/customer" tenantId={provider.tenantId} places={places.data} onOpen={onOpen}
        emptyText="You see customers that you added or invited, or who live in your locations."
      />
      {isRegistering && (
        <RegisterCustomerDialog provider={provider} places={places.data} placesError={places.error} onClose={() => setIsRegistering(false)} onRegistered={onOpen} />
      )}
    </>
  )
}
