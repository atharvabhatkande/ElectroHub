import { useAllPages } from "@/hooks/useApiQuery"
import type { CustomerMeterResponse } from "@/types/api"

/** The installed meters of the logged-in customer at one provider */
export function useOwnMeters(tenantId: string) {
  return useAllPages<CustomerMeterResponse>("/platform/customer/meters", { tenantId })
}
