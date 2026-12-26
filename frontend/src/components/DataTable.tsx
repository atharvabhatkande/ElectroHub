import { ArrowDown, ArrowUp, ArrowUpDown } from "lucide-react"
import type { ReactNode } from "react"
import { EmptyState, ErrorState } from "@/components/States"
import { Skeleton } from "@/components/ui/skeleton"
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table"

export type Column<T> = {
  header: string
  cell: (row: T) => ReactNode
  /** Name of the sort field in the backend. Without it the column cannot be sorted. */
  sortField?: string
  className?: string
}

export type Sort = { name: string; sortDirection: "asc" | "desc" }

type DataTableProps<T> = {
  columns: Column<T>[]
  /** undefined while loading */
  rows: T[] | undefined
  getRowId: (row: T) => string | number
  error?: unknown
  onRetry?: () => void
  emptyTitle: string
  emptyText?: string
  sort?: Sort
  onSortChange?: (sort: Sort) => void
}

/** A table that also shows the loading, error and empty state. An error replaces old rows, so nobody reads outdated data. */
export function DataTable<T>({ columns, rows, getRowId, error, onRetry, emptyTitle, emptyText, sort, onSortChange }: DataTableProps<T>) {
  if (error) return <Frame><ErrorState error={error} onRetry={onRetry} /></Frame>
  if (rows?.length === 0) return <Frame><EmptyState title={emptyTitle} text={emptyText} /></Frame>

  function changeSort(field: string) {
    const isAscending = sort?.name === field && sort.sortDirection === "asc"
    onSortChange?.({ name: field, sortDirection: isAscending ? "desc" : "asc" })
  }

  return (
    <Frame>
      <Table>
        <TableHeader className="bg-muted/60">
          <TableRow>
            {columns.map(({ header, sortField, className }) => {
              const direction = sortField && sort?.name === sortField ? sort.sortDirection : undefined
              const Icon = direction === "asc" ? ArrowUp : direction === "desc" ? ArrowDown : ArrowUpDown
              return (
                <TableHead key={header} className={className} aria-sort={direction && (direction === "asc" ? "ascending" : "descending")}>
                  {sortField && onSortChange ? (
                    <button type="button" className="hover:text-primary flex items-center gap-1" onClick={() => changeSort(sortField)}>
                      {header} <Icon className="size-3.5 opacity-60" aria-hidden />
                    </button>
                  ) : (
                    header
                  )}
                </TableHead>
              )
            })}
          </TableRow>
        </TableHeader>
        <TableBody>
          {rows
            ? rows.map((row) => (
                <TableRow key={getRowId(row)}>
                  {columns.map(({ header, cell, className }) => (
                    <TableCell key={header} className={className}>{cell(row)}</TableCell>
                  ))}
                </TableRow>
              ))
            : [1, 2, 3].map((line) => (
                <TableRow key={line} aria-hidden>
                  {columns.map(({ header }) => (
                    <TableCell key={header}><Skeleton className="h-4 w-24" /></TableCell>
                  ))}
                </TableRow>
              ))}
        </TableBody>
      </Table>
    </Frame>
  )
}

function Frame({ children }: { children: ReactNode }) {
  return <div className="bg-card overflow-hidden rounded-lg border shadow-xs">{children}</div>
}
