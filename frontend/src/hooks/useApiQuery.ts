import { useQueries, useQuery } from "@tanstack/react-query"
import { getData, getFile, type Params } from "@/api/client"
import { useCurrentUser } from "@/auth/AuthContext"
import type { CurrentUser } from "@/auth/roles"
import type { Page } from "@/types/api"

/**
 * The cache key contains who is logged in, for which provider, the address and the parameters (also a "tenantId").
 * So an answer for one user or provider is never shown to another one.
 */
function getOwner(user: CurrentUser, url: string, params: Params) {
  return [user.kind, user.tenantId, user.id, url, params.tenantId]
}

/** Where the address is in the key. useSave uses it to find the lists that must be loaded again. */
export const URL_POSITION = 3

/**
 * Loads data from the backend: const staff = useApiQuery<Page<StaffResponse>>("/platform/staff", { page: 0 })
 * With isEnabled = false it waits, for example until a provider is chosen.
 */
export function useApiQuery<T>(url: string, params: Params = {}, isEnabled = true) {
  const owner = getOwner(useCurrentUser(), url, params)
  return useQuery({
    queryKey: [...owner, params],
    enabled: isEnabled,
    queryFn: ({ signal }) => getData<T>(url, params, signal),
    // While the next page loads, keep the old one on the screen, but only for the same user, provider and address
    placeholderData: (previous, previousQuery) => {
      const isSameOwner = owner.every((part, index) => part === previousQuery?.queryKey[index])
      return isSameOwner ? previous : undefined
    },
  })
}

/**
 * How many records exist for each filter, for example complaints by status. The backend has no statistics, but every list knows its total number.
 * So one record per filter is enough. The numbers appear together, as soon as all of them are known.
 */
export function useTotals(url: string, filters: Params[], isEnabled = true) {
  const user = useCurrentUser()
  return useQueries({
    queries: filters.map((filter) => {
      const params = { ...filter, size: 1 }
      return {
        queryKey: [...getOwner(user, url, params), params],
        enabled: isEnabled,
        queryFn: ({ signal }: { signal: AbortSignal }) => getData<Page<unknown>>(url, params, signal),
      }
    }),
    combine: (results) => ({
      totals: results.every(({ data }) => data) ? results.map(({ data }) => data!.totalElements) : undefined,
      error: results.find(({ error }) => error)?.error,
      refetch: () => results.forEach((result) => void result.refetch()),
    }),
  })
}

/** Loads a private file with the token. The key contains the owner like above. A photo never changes, so it is loaded only once. */
export function useFile(url: string, params: Params = {}) {
  return useQuery({
    queryKey: [...getOwner(useCurrentUser(), url, params), params, "file"],
    staleTime: Infinity,
    queryFn: ({ signal }) => getFile(url, params, signal),
  })
}

/**
 * Loads a complete list, 100 records with each request. For select boxes, and for lists that the backend cannot search,
 * such as locations and providers. Do not use it for lists that grow without end, such as bills.
 */
export function useAllPages<T>(url: string, params: Params = {}, isEnabled = true) {
  const owner = getOwner(useCurrentUser(), url, params)
  return useQuery({
    queryKey: [...owner, params, "all pages"],
    enabled: isEnabled,
    queryFn: async ({ signal }) => {
      const rows: T[] = []
      let page = 0
      let isLast = false
      while (!isLast) {
        const answer = await getData<Page<T>>(url, { ...params, page, size: 100 }, signal)
        rows.push(...answer.data)
        isLast = answer.last
        page++
      }
      return rows
    },
  })
}

/**
 * Like useAllPages, for the lists of the provider side that have no total number (locations and meter types).
 * "toRows" makes table rows out of an answer. The backend counts exactly these rows, so fewer than 100 means: this was the last page.
 */
export function useAllLists<TAnswer, TRow>(url: string, toRows: (answer: TAnswer[]) => TRow[], isEnabled = true) {
  const owner = getOwner(useCurrentUser(), url, {})
  return useQuery({
    queryKey: [...owner, "all lists"],
    enabled: isEnabled,
    queryFn: async ({ signal }) => {
      const rows: TRow[] = []
      let page = 0
      let isLast = false
      while (!isLast) {
        const newRows = toRows(await getData<TAnswer[]>(url, { page, size: 100 }, signal))
        rows.push(...newRows)
        isLast = newRows.length < 100
        page++
      }
      return rows
    },
  })
}
