import type { ReactNode } from "react"
import { Link } from "react-router"
import { ErrorState } from "@/components/States"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"

/** The frame for a row of number cards */
export function NumberGrid({ children }: { children: ReactNode }) {
  return <section aria-label="Numbers" className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{children}</section>
}

type DashboardCardProps = {
  title: string
  description?: string
  error?: unknown
  onRetry?: () => void
  isLoading: boolean
  /** Shown instead of the content if there is nothing to show */
  emptyText?: string | false
  children: ReactNode
}

/** A card for a chart or a short list, with its loading, error and empty state */
export function DashboardCard({ title, description, error, onRetry, isLoading, emptyText, children }: DashboardCardProps) {
  // min-w-0 lets long texts end with "..." instead of making the page wider than a phone
  return (
    <Card className="min-w-0">
      <CardHeader>
        <CardTitle>{title}</CardTitle>
        {description && <CardDescription>{description}</CardDescription>}
      </CardHeader>
      <CardContent>
        {error ? <ErrorState error={error} onRetry={onRetry} /> : isLoading ? <Skeleton className="h-32" /> : emptyText ? <p className="text-muted-foreground text-sm">{emptyText}</p> : children}
      </CardContent>
    </Card>
  )
}

export type LinkItem = { id: string | number; path: string; title: string; text: string; status?: ReactNode }

/** A short list. Every row opens a record. */
export function LinkList({ items }: { items: LinkItem[] }) {
  return (
    <ul className="-mx-2 divide-y">
      {items.map(({ id, path, title, text, status }) => (
        <li key={id}>
          <Link to={path} className="hover:bg-accent focus-visible:ring-ring/50 flex items-center gap-3 rounded-md px-2 py-2.5 text-sm outline-none focus-visible:ring-[3px]">
            <span className="min-w-0 flex-1">
              <span className="block truncate font-medium">{title}</span>
              <span className="text-muted-foreground block truncate">{text}</span>
            </span>
            {status}
          </Link>
        </li>
      ))}
    </ul>
  )
}
