import { useMutation, useQueryClient } from "@tanstack/react-query"
import { URL_POSITION } from "@/hooks/useApiQuery"

/**
 * Sends a change to the backend and then loads the lists again that show it:
 *
 *   const save = useSave(createState, ["/platform/state"])
 *   await save.mutateAsync({ name: "Goa", stateHeadEmail: "..." })
 *
 * "urls" are the beginnings of the addresses. mutateAsync is finished when the visible lists are up to date.
 */
export function useSave<TInput, TResult>(send: (input: TInput) => Promise<TResult>, urls: string[]) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: send,
    onSuccess: () =>
      queryClient.invalidateQueries({
        predicate: ({ queryKey }) => urls.some((url) => String(queryKey[URL_POSITION]).startsWith(url)),
      }),
  })
}
