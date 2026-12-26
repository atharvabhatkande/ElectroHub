import { useState } from "react"
import { DataTable, type Column, type Sort } from "@/components/DataTable"
import { FilterBar, FilterSelect } from "@/components/Filters"
import { PageHeader } from "@/components/PageHeader"
import { Pagination } from "@/components/Pagination"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { AddInvoiceDialog } from "@/features/invoices/AddInvoiceDialog"
import { InvoiceStatusDialog } from "@/features/invoices/InvoiceStatusDialog"
import { ALL_INVOICES_URL, toInvoices, type Invoice } from "@/features/invoices/invoices"
import { toProviderOptions, useProviders } from "@/features/providers/useProviders"
import { useApiQuery } from "@/hooks/useApiQuery"
import { formatDate, formatMoney } from "@/lib/format"
import type { AllTenantBillingResponse, Page, TenantBillingResponse } from "@/types/api"

/** Puts the rows of one page back into the order that the grouping has destroyed */
function sortInvoices(invoices: Invoice[], { name, sortDirection }: Sort) {
  const getValue = (invoice: Invoice) =>
    name === "amount" ? invoice.amount : name === "id" ? invoice.tenantBillingId : Date.parse(name === "dueDate" ? invoice.dueDate : invoice.billingDate)
  return invoices.toSorted((a, b) => (getValue(a) - getValue(b)) * (sortDirection === "asc" ? 1 : -1))
}

/** Invoices of the service company to the electricity providers. They have nothing to do with the bills of customers. */
export default function InvoicesPage() {
  const providers = useProviders()
  const [providerId, setProviderId] = useState("")
  const [page, setPage] = useState(0)
  const [sort, setSort] = useState<Sort>({ name: "id", sortDirection: "desc" })
  const [isAdding, setIsAdding] = useState(false)
  const [changing, setChanging] = useState<Invoice>()

  const url = providerId ? `/platform/tenant-billing/tenant/${providerId}/page/{page}` : ALL_INVOICES_URL
  const { data, error, refetch } = useApiQuery<Page<AllTenantBillingResponse | TenantBillingResponse>>(url, { page, size: 10, ...sort })
  const rows = data && sortInvoices(toInvoices(data.data), sort)

  const columns: Column<Invoice>[] = [
    { header: "No.", sortField: "id", cell: (invoice) => invoice.tenantBillingId },
    { header: "Provider", cell: (invoice) => invoice.providerName },
    { header: "Amount", sortField: "amount", className: "tabular-nums", cell: (invoice) => formatMoney(invoice.amount) },
    { header: "Invoice date", sortField: "billingDate", cell: (invoice) => formatDate(invoice.billingDate) },
    { header: "Due date", sortField: "dueDate", cell: (invoice) => formatDate(invoice.dueDate) },
    { header: "Status", cell: (invoice) => <StatusBadge status={invoice.billingStatus} /> },
    {
      header: "Actions",
      cell: (invoice) => (
        <Button size="sm" variant="outline" aria-label={`Change status of invoice ${invoice.tenantBillingId}`} onClick={() => setChanging(invoice)}>Change status</Button>
      ),
    },
  ]

  return (
    <>
      <PageHeader
        title="Provider invoices" description="Invoices of the service company to the electricity providers"
        actions={<Button onClick={() => setIsAdding(true)}>Create invoice</Button>}
      />
      <FilterBar>
        <FilterSelect
          label="Provider" value={providerId} options={toProviderOptions(providers.data) ?? []}
          onChange={(id) => { setProviderId(id); setPage(0) }}
        />
      </FilterBar>
      <div className="space-y-3">
        <DataTable
          columns={columns} rows={rows} getRowId={(invoice) => invoice.tenantBillingId} error={error} onRetry={() => void refetch()}
          emptyTitle="No invoices" sort={sort} onSortChange={(newSort) => { setSort(newSort); setPage(0) }}
        />
        {data && !error && <Pagination page={data} onPageChange={setPage} />}
      </div>
      {isAdding && <AddInvoiceDialog onClose={() => setIsAdding(false)} />}
      {changing && <InvoiceStatusDialog invoice={changing} onClose={() => setChanging(undefined)} />}
    </>
  )
}
