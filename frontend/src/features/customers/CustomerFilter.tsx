import { FixedFilter } from "@/components/Filters"
import { useApiQuery } from "@/hooks/useApiQuery"
import type { CustomerDetailsResponse } from "@/types/api"

/** Shows on the provider pages for bills and complaints that only one customer is listed */
export function CustomerFilter({ customerId, onRemove }: { customerId: string; onRemove: () => void }) {
  const { data: customer } = useApiQuery<CustomerDetailsResponse>(`/tenant/customer/${encodeURIComponent(customerId)}`)
  return <div className="mb-4 flex"><FixedFilter text={`Only ${customer?.customerName ?? "one customer"}`} onRemove={onRemove} /></div>
}
