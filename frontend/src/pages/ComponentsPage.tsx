import { useState } from "react"
import { toast } from "sonner"
import { ApiError } from "@/api/apiError"
import { DataTable, type Sort } from "@/components/DataTable"
import { ConfirmDialog, Modal } from "@/components/Dialogs"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { SelectField, TextField } from "@/components/FormFields"
import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { Pagination } from "@/components/Pagination"
import { PhotoUpload } from "@/components/PhotoUpload"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"

type Example = { id: number; name: string; status: "ACTIVE" | "PENDING" | "ESCALATED" }
const EXAMPLES: Example[] = [
  { id: 1, name: "Example A", status: "ACTIVE" },
  { id: 2, name: "Example B", status: "PENDING" },
  { id: 3, name: "Example C", status: "ESCALATED" },
]
const wait = () => new Promise<void>((resolve) => setTimeout(resolve, 600))

/** Development only (npm run dev): every shared component in one place, to try it and to copy its use */
export default function ComponentsPage() {
  const [open, setOpen] = useState<"modal" | "confirm">()
  const [page, setPage] = useState(0)
  const [status, setStatus] = useState("")
  const [search, setSearch] = useState("")
  const [sort, setSort] = useState<Sort>({ name: "name", sortDirection: "asc" })
  const rows = EXAMPLES.filter((row) => (!status || row.status === status) && row.name.toLowerCase().includes(search.toLowerCase()))
  const columns = [
    { header: "Name", sortField: "name", cell: (row: Example) => row.name },
    { header: "Status", cell: (row: Example) => <StatusBadge status={row.status} /> },
  ]

  return (
    <div className="mx-auto max-w-7xl space-y-8 p-6">
      <PageHeader
        title="Shared components" description="Only in development. The rows are examples and not data of the backend."
        actions={<><Button onClick={() => setOpen("modal")}>Open dialog</Button><Button variant="destructive" onClick={() => setOpen("confirm")}>Ask first</Button></>}
      />
      <section>
        <FilterBar>
          <SearchInput label="Search name" onSearch={setSearch} />
          <FilterSelect label="Status" value={status} onChange={setStatus} options={EXAMPLES.map((row) => ({ value: row.status, label: row.status }))} />
        </FilterBar>
        <DataTable columns={columns} rows={sort.sortDirection === "asc" ? rows : rows.toReversed()} getRowId={(row) => row.id} emptyTitle="Nothing found" sort={sort} onSortChange={setSort} />
        <div className="mt-3"><Pagination page={{ data: rows, page, size: 3, totalElements: 9, totalPages: 3, last: page === 2 }} onPageChange={setPage} /></div>
      </section>
      <section className="grid gap-6 lg:grid-cols-2">
        <DataTable columns={columns} rows={undefined} getRowId={(row) => row.id} emptyTitle="" />
        <DataTable columns={columns} rows={[]} getRowId={(row) => row.id} error={new ApiError(500, "Example of an error")} onRetry={() => toast.info("Trying again")} emptyTitle="" />
      </section>
      <section className="grid gap-6 lg:grid-cols-2">
        <div className="space-y-4">
          <TextField label="Text" hint="A hint" />
          <TextField label="Text with error" error="Cannot be empty" />
          <SelectField label="Select"><option>One</option><option>Two</option></SelectField>
        </div>
        <div className="space-y-4">
          <PhotoUpload label="Choose a photo" onUpload={async () => { await wait(); toast.success("Example finished, nothing was sent") }} />
          <Message type="info">Information</Message>
          <Message type="success">Success</Message>
        </div>
      </section>
      <Modal title="Dialog" description="Usually contains a form." isOpen={open === "modal"} onClose={() => setOpen(undefined)}><TextField label="Name" /></Modal>
      <ConfirmDialog title="Are you sure?" text="This is only an example." confirmLabel="Yes, do it" isOpen={open === "confirm"} onClose={() => setOpen(undefined)} onConfirm={wait} />
    </div>
  )
}
