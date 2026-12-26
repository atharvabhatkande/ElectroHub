import { CircleAlert, CircleCheck, Info } from "lucide-react"
import type { ReactNode } from "react"
import { cn } from "@/lib/utils"

const STYLES = {
  error: { icon: CircleAlert, className: "border-destructive/40 bg-destructive/8 text-destructive" },
  success: { icon: CircleCheck, className: "border-success/40 bg-success/8 text-success" },
  info: { icon: Info, className: "border-border bg-muted text-foreground" },
}

/** A message inside the page, for example above a form */
export function Message({ type, children }: { type: keyof typeof STYLES; children: ReactNode }) {
  const { icon: Icon, className } = STYLES[type]
  return (
    <div role={type === "error" ? "alert" : "status"} className={cn("flex gap-2.5 rounded-md border px-3 py-2.5 text-sm", className)}>
      <Icon className="mt-0.5 size-4 shrink-0" aria-hidden />
      <div>{children}</div>
    </div>
  )
}
