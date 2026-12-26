import { useState } from "react"
import { DataTable, type Column, type Sort } from "@/components/DataTable"
import { FilterBar, SearchInput } from "@/components/Filters"
import { Pagination } from "@/components/Pagination"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { PlaceFilter } from "@/features/places/PlaceFilter"
import { NO_PLACE, type PlaceRow } from "@/features/places/places"
import { useApiQuery } from "@/hooks/useApiQuery"
import type { CustomerResponse, Page } from "@/types/api"

type CustomerListProps = {
  url: "/platform/crm/customer" | "/tenant/customer"
  /** Only for the service company. On the provider side the backend takes the provider from the token. */
  tenantId?: string
  /** Areas of the provider, for the two filters */
  places: PlaceRow[] | undefined
  onOpen: (customerId: number) => void
  emptyText: string
}

/** Customers of one provider. Search, filters, order and pages are done by the backend. */
export function CustomerList({ url, tenantId, places, onOpen, emptyText }: CustomerListProps) {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState("")
  const [place, setPlace] = useState(NO_PLACE)
  const [sort, setSort] = useState<Sort>({ name: "id", sortDirection: "desc" })
  const { data, error, refetch } = useApiQuery<Page<CustomerResponse>>(url, {
    tenantId, page, size: 10, ...sort, search: search || undefined, cityId: place.cityId || undefined, areaId: place.areaId || undefined,
  })

  const columns: Column<CustomerResponse>[] = [
    { header: "Name", sortField: "name", cell: (customer) => customer.customerName },
    { header: "Email", sortField: "username", cell: (customer) => customer.customerEmail },
    { header: "Mobile", cell: (customer) => customer.mobileNo },
    { header: "Status", cell: (customer) => <StatusBadge status={customer.active ? "ACTIVE" : "INACTIVE"} /> },
    {
      header: "Actions",
      cell: (customer) => <Button size="sm" variant="outline" aria-label={`Details of ${customer.customerEmail}`} onClick={() => onOpen(customer.customerId)}>Details</Button>,
    },
  ]

  return (
    <>
      <FilterBar>
        <SearchInput label="Search name, email or mobile" onSearch={(text) => { setSearch(text); setPage(0) }} />
        <PlaceFilter rows={places} levels={["city", "area"]} value={place} onChange={(newPlace) => { setPlace(newPlace); setPage(0) }} />
      </FilterBar>
      <div className="space-y-3">
        <DataTable
          columns={columns} rows={data?.data} getRowId={(customer) => customer.customerId} error={error} onRetry={() => void refetch()}
          emptyTitle="No customers found" emptyText={emptyText} sort={sort} onSortChange={(newSort) => { setSort(newSort); setPage(0) }}
        />
        {data && !error && <Pagination page={data} onPageChange={setPage} />}
      </div>
    </>
  )
}
