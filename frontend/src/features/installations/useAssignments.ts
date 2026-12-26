import { useAllPages } from "@/hooks/useApiQuery"
import type { ConnectionRequestResponse } from "@/types/api"

/** Every technician job that this city head has given for a provider. The backend cannot filter this list. */
export function useAssignments(tenantId: string) {
  return useAllPages<ConnectionRequestResponse>("/platform/city-head/assigned", { tenantId, name: "id", sortDirection: "desc" })
}
