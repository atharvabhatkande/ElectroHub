import { Zap } from "lucide-react"
import { cn } from "@/lib/utils"

/** Logo and name of the application. The text colour comes from the surrounding element. */
export function Wordmark({ showText = true, className }: { showText?: boolean; className?: string }) {
  return (
    <span className={cn("flex items-center gap-2.5", className)}>
      <span className="bg-brand flex size-8 shrink-0 items-center justify-center rounded-md text-slate-900">
        <Zap className="size-4.5 fill-current" aria-hidden />
      </span>
      <span className={showText ? "leading-tight" : "sr-only"}>
        <span className="block text-sm font-semibold">Electricity Service</span>
        <span className="block text-xs opacity-75">Management</span>
      </span>
    </span>
  )
}
