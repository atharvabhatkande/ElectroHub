import { useSearchParams } from "react-router"
import { useCurrentUser } from "@/auth/AuthContext"
import { PageHeader } from "@/components/PageHeader"
import { BillList } from "@/features/bills/BillList"
import { BillPage } from "@/features/bills/BillPage"
import { CustomerFilter } from "@/features/customers/CustomerFilter"

/** Electricity bills of the customers of the own provider, read only. ?customer=3 shows only the bills of one customer. */
export default function TenantBillsPage() {
  const user = useCurrentUser()
  const [searchParams, setSearchParams] = useSearchParams()
  const billId = searchParams.get("bill")
  const customerId = searchParams.get("customer") ?? undefined

  if (billId) {
    return <BillPage url="/tenant/bill" billId={billId} providerName={user.providerName} onBack={() => setSearchParams(customerId ? { customer: customerId } : {})} />
  }
  return (
    <>
      <PageHeader title="Bills" description="Electricity bills of your customers. The service company creates them." />
      {customerId && <CustomerFilter customerId={customerId} onRemove={() => setSearchParams({})} />}
      <BillList
        key={customerId} url="/tenant/bill" params={{ customerId }} emptyText="Bills appear here after a biller has created them."
        onOpen={(id) => setSearchParams({ ...(customerId && { customer: customerId }), bill: String(id) })}
      />
    </>
  )
}
