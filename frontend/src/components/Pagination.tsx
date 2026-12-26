import { ChevronLeft, ChevronRight } from "lucide-react"
import { Button } from "@/components/ui/button"
import type { Page } from "@/types/api"

/** For every list of type Page<T>. The backend counts pages from 0, people from 1. */
export function Pagination({ page, onPageChange }: { page: Page<unknown>; onPageChange: (page: number) => void }) {
  if (page.totalElements === 0) return null
  return (
    <nav aria-label="Pages" className="flex flex-wrap items-center justify-between gap-3 px-1 text-sm">
      <span className="text-muted-foreground">
        {page.totalElements} {page.totalElements === 1 ? "entry" : "entries"}
      </span>
      <span className="flex items-center gap-2">
        <Button variant="outline" size="icon-sm" aria-label="Previous page" disabled={page.page === 0} onClick={() => onPageChange(page.page - 1)}>
          <ChevronLeft />
        </Button>
        Page {page.page + 1} of {Math.max(page.totalPages, 1)}
        <Button variant="outline" size="icon-sm" aria-label="Next page" disabled={page.last} onClick={() => onPageChange(page.page + 1)}>
          <ChevronRight />
        </Button>
      </span>
    </nav>
  )
}
