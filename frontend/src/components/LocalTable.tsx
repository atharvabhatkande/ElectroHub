import { useState } from "react"
import { DataTable, type Column } from "@/components/DataTable"
import { Pagination } from "@/components/Pagination"

const PAGE_SIZE = 10

type LocalTableProps<T> = {
  columns: Column<T>[]
  /** All rows after filtering, undefined while loading */
  rows: T[] | undefined
  getRowId: (row: T) => string | number
  error?: unknown
  onRetry?: () => void
  emptyTitle: string
  emptyText?: string
}

/** A table that divides an already loaded list (useAllPages) into pages. Give it a key made of the filters: then it starts on page 1 again. */
export function LocalTable<T>({ rows, ...tableProps }: LocalTableProps<T>) {
  const [wantedPage, setWantedPage] = useState(0)
  const totalPages = Math.ceil((rows?.length ?? 0) / PAGE_SIZE)
  const page = Math.min(wantedPage, Math.max(totalPages - 1, 0))
  const pageRows = rows?.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE)

  return (
    <div className="space-y-3">
      <DataTable rows={pageRows} {...tableProps} />
      {rows && !tableProps.error && (
        <Pagination
          page={{ data: rows, page, size: PAGE_SIZE, totalElements: rows.length, totalPages, last: page >= totalPages - 1 }}
          onPageChange={setWantedPage}
        />
      )}
    </div>
  )
}
