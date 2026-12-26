import { useEffect } from "react"

/** Changes the title of the browser tab */
export function usePageTitle(title: string) {
  useEffect(() => {
    document.title = `${title} | Electricity Service Management`
  }, [title])
}
