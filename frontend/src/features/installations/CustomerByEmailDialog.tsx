import { Modal } from "@/components/Dialogs"
import { EmptyState, ErrorState } from "@/components/States"
import { Skeleton } from "@/components/ui/skeleton"
import { CustomerDetails } from "@/features/customers/CustomerDetails"
import { useApiQuery } from "@/hooks/useApiQuery"
import type { CustomerDetailsResponse, CustomerResponse, Page } from "@/types/api"

/** The installation list contains only the email of a customer. So the first request finds the ID, the second one the details. */
export function CustomerByEmailDialog({ email, tenantId, onClose }: { email: string; tenantId: string; onClose: () => void }) {
  const found = useApiQuery<Page<CustomerResponse>>("/platform/crm/customer", { tenantId, search: email, size: 100 })
  const customerId = found.data?.data.find((customer) => customer.customerEmail === email)?.customerId
  const details = useApiQuery<CustomerDetailsResponse>(`/platform/crm/customer/${customerId}`, { tenantId }, !!customerId)
  const error = found.error ?? details.error
  return (
    <Modal title="Customer" isOpen onClose={onClose}>
      {error ? (
        <ErrorState error={error} />
      ) : details.data ? (
        <CustomerDetails customer={details.data} />
      ) : found.data && !customerId ? (
        <EmptyState title="Customer not found" />
      ) : (
        <Skeleton className="h-64" />
      )}
    </Modal>
  )
}
