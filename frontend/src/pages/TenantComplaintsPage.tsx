import { useSearchParams } from "react-router"
import { useCurrentUser } from "@/auth/AuthContext"
import { CALL_CENTRE_ROLES } from "@/auth/roles"
import { PageHeader } from "@/components/PageHeader"
import { EmptyState } from "@/components/States"
import { TenantComplaint } from "@/features/complaints/TenantComplaint"
import { TenantComplaintList } from "@/features/complaints/TenantComplaintList"
import { CustomerFilter } from "@/features/customers/CustomerFilter"

/** Provider staff: complaints. ?complaint=5 shows one of them, ?customer=3 only the complaints of one customer, ?status=FIXED starts with this filter. */
export default function TenantComplaintsPage() {
  const user = useCurrentUser()
  const [searchParams, setSearchParams] = useSearchParams()
  const complaintId = searchParams.get("complaint")
  const customerId = searchParams.get("customer") ?? undefined
  const isCallCentre = CALL_CENTRE_ROLES.includes(user.role)

  if (complaintId) return <TenantComplaint key={complaintId} complaintId={complaintId} onBack={() => setSearchParams(customerId ? { customer: customerId } : {})} />
  if (isCallCentre && user.locations.length === 0) {
    return (
      <>
        <PageHeader title="Complaints" />
        <EmptyState title="No areas are assigned to you yet" text="You see the complaints of your areas. The operational head assigns them on the page “Call centres”. Reload this page after that." />
      </>
    )
  }
  return (
    <>
      <PageHeader
        title="Complaints" description={isCallCentre ? `Your areas: ${user.locations.map((location) => location.name).join(", ")}` : "All complaints of your organisation"}
      />
      {customerId && <CustomerFilter customerId={customerId} onRemove={() => setSearchParams({})} />}
      <TenantComplaintList
        key={customerId} customerId={customerId} startStatus={searchParams.get("status") ?? undefined}
        onOpen={(id) => setSearchParams({ ...(customerId && { customer: customerId }), complaint: String(id) })}
      />
    </>
  )
}
