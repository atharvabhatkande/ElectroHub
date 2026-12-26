import { CircleAlert, Inbox } from "lucide-react"
import type { ReactNode } from "react"
import { getErrorMessage } from "@/api/apiError"
import { Button } from "@/components/ui/button"

/** Instead of an empty table. "action" is usually a button such as "Add customer". */
export function EmptyState({ title, text, action }: { title: string; text?: string; action?: ReactNode }) {
  return (
    <div className="flex flex-col items-center gap-2 px-4 py-12 text-center">
      <Inbox className="text-muted-foreground size-8" aria-hidden />
      <p className="font-medium">{title}</p>
      {text && <p className="text-muted-foreground max-w-sm text-sm">{text}</p>}
      {action}
    </div>
  )
}

/** Show this instead of old data when a request failed */
export function ErrorState({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  return (
    <div role="alert" className="flex flex-col items-center gap-2 px-4 py-12 text-center">
      <CircleAlert className="text-destructive size-8" aria-hidden />
      <p className="font-medium">This could not be loaded</p>
      <p className="text-muted-foreground max-w-sm text-sm">{getErrorMessage(error)}</p>
      {onRetry && (
        <Button variant="outline" size="sm" className="mt-2" onClick={onRetry}>
          Try again
        </Button>
      )}
    </div>
  )
}
