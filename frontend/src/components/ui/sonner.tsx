import { Toaster as Sonner } from "sonner"
import { useTheme } from "@/hooks/useTheme"

/** Shows short messages. Use it with: toast.success("Name saved") from "sonner" */
export function Toaster() {
  const { theme } = useTheme()
  return <Sonner theme={theme} position="bottom-right" richColors closeButton />
}
