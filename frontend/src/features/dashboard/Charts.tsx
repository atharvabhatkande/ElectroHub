import type { ReactNode } from "react"
import { Link } from "react-router"

// Simple charts out of normal HTML. The number is always written next to its bar, so nobody has to guess a length or a colour.

/** The longest bar has 100 percent. A value above 0 always stays visible. */
function getPercent(value: number, values: number[]) {
  return value === 0 ? 0 : Math.max((value / Math.max(...values)) * 100, 2)
}

export type Bar = { label: string; value: number; /** Makes the row a link */ path?: string }

/** Lying bars, to compare groups such as the statuses of complaints */
export function BarChart({ label, bars }: { label: string; bars: Bar[] }) {
  const values = bars.map((bar) => bar.value)
  return (
    <ul aria-label={label} className="space-y-1">
      {bars.map((bar) => (
        <li key={bar.label}>
          <Row path={bar.path}>
            <span className="w-28 shrink-0 text-sm">{bar.label}</span>
            <span aria-hidden className="h-4 flex-1">
              <span className="bg-primary block h-full rounded-r-sm" style={{ width: `${getPercent(bar.value, values)}%` }} />
            </span>
            <span className="w-10 shrink-0 text-right text-sm font-medium tabular-nums">{bar.value}</span>
          </Row>
        </li>
      ))}
    </ul>
  )
}

function Row({ path, children }: { path?: string; children: ReactNode }) {
  const className = "flex items-center gap-3 rounded-md py-1.5"
  return path ? <Link to={path} className={`${className} hover:bg-accent focus-visible:ring-ring/50 outline-none focus-visible:ring-[3px]`}>{children}</Link> : <div className={className}>{children}</div>
}

export type MonthValue = {
  /** "2026-12" */
  month: string | null
  value: number
  /** The value as text above the column */
  text: string
}

/** Standing bars for months, the oldest on the left */
export function MonthChart({ label, months }: { label: string; months: MonthValue[] }) {
  const values = months.map(({ value }) => value)
  return (
    <ol aria-label={label} className="flex gap-2 sm:gap-4">
      {months.map(({ month, value, text }) => (
        <li key={month} className="flex min-w-0 flex-1 flex-col items-center gap-1 text-xs">
          <span className="flex h-40 w-full flex-col items-center justify-end gap-1">
            <span className="font-medium tabular-nums">{text}</span>
            <span aria-hidden className="bg-primary w-full max-w-10 rounded-t-sm" style={{ height: `${getPercent(value, values) * 0.85}%` }} />
          </span>
          <span className="text-muted-foreground w-full border-t pt-1.5 text-center">{getShortMonth(month)}</span>
        </li>
      ))}
    </ol>
  )
}

/** "2026-12" becomes "Dec 26" */
function getShortMonth(month: string | null) {
  return month ? new Date(`${month}-01T00:00:00`).toLocaleDateString("en-GB", { month: "short", year: "2-digit" }) : "Unknown"
}
