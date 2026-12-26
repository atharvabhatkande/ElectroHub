import { Link } from "react-router"
import { Card, CardContent } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import type { Count } from "@/features/dashboard/counts"
import { useTotals } from "@/hooks/useApiQuery"

type NumberCardProps = {
  label: string
  path: string
  /** undefined while loading. An unknown number is never shown as 0. */
  value: number | undefined
  error?: unknown
}

/** One number. The whole card is a link to the page with the records. */
export function NumberCard({ label, path, value, error }: NumberCardProps) {
  return (
    <Card className="hover:border-ring focus-within:ring-ring/50 relative py-4 focus-within:ring-[3px]">
      <CardContent className="px-5">
        <Link to={path} className="text-muted-foreground text-sm outline-none after:absolute after:inset-0">{label}</Link>
        <div className="mt-1 flex h-9 items-center text-2xl font-semibold tabular-nums">
          {error ? <span className="text-destructive text-sm font-normal">Could not be loaded</span> : (value ?? <Skeleton className="h-7 w-12" />)}
        </div>
      </CardContent>
    </Card>
  )
}

/** The total number of a list in the backend */
export function CountCard({ count: { label, path, url, params = {} } }: { count: Count }) {
  const { totals, error } = useTotals(url, [params])
  return <NumberCard label={label} path={path} value={totals?.[0]} error={error} />
}
