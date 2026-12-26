import { QueryClient } from "@tanstack/react-query"
import { ApiError } from "@/api/apiError"

/** Keeps answers of the backend in memory only. AuthProvider empties it at every login and logout. */
export function createQueryClient() {
  return new QueryClient({
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        // "Not found" or "not allowed" will not change by asking again. A server problem may.
        retry: (failures, error) => failures < 1 && (!(error instanceof ApiError) || error.status === 0 || error.status >= 500),
        refetchOnWindowFocus: false,
      },
    },
  })
}
