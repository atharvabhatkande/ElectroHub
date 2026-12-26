import { LoaderCircle } from "lucide-react"

export function Spinner({ className = "size-4" }: { className?: string }) {
  return <LoaderCircle className={`animate-spin ${className}`} aria-hidden />
}

/** For the short moment before a page can be shown */
export function FullPageSpinner({ text }: { text: string }) {
  return (
    <div role="status" className="text-muted-foreground flex min-h-svh flex-col items-center justify-center gap-3 text-sm">
      <Spinner className="size-7" />
      {text}
    </div>
  )
}
