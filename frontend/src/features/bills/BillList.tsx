import { useState } from "react"
import type { Params } from "@/api/client"
import { DataTable, type Column, type Sort } from "@/components/DataTable"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { Pagination } from "@/components/Pagination"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { useApiQuery } from "@/hooks/useApiQuery"
import { formatDate, formatMoney, formatMonth, formatUnits, getLastMonths } from "@/lib/format"
import type { CustomerMeterBillResponse, Page } from "@/types/api"

export type BillUrl = "/platform/biller/bills" | "/platform/customer/bills" | "/tenant/bill"

const MONTHS = getLastMonths(24).map((month) => ({ value: month, label: formatMonth(month) }))
const STATUSES = [{ value: "PENDING", label: "Pending" }, { value: "DUE", label: "Due" }, { value: "PAID", label: "Paid" }]

type BillListProps = {
  url: BillUrl
  /** Always sent, for example the provider and the area. Give the list a key made of them. */
  params?: Params
  /** The meter filter at the beginning, if somebody comes from the page of a meter */
  startMeterNo?: string
  /** Offers these meters in a select box. Without it, a complete meter number can be typed. */
  ownMeters?: string[]
  /** A customer sees only the own bills and does not need the own name in every row */
  isCustomer?: boolean
  onOpen: (billId: number) => void
  emptyText: string
}

/** Electricity bills for the biller, the customer and the provider. Filters, order and pages are done by the backend. */
export function BillList({ url, params, startMeterNo = "", ownMeters, isCustomer, onOpen, emptyText }: BillListProps) {
  const [page, setPage] = useState(0)
  const [meterNo, setMeterNo] = useState(startMeterNo)
  const [month, setMonth] = useState("")
  const [status, setStatus] = useState("")
  const [sort, setSort] = useState<Sort>({ name: "id", sortDirection: "desc" })
  const { data, error, refetch } = useApiQuery<Page<CustomerMeterBillResponse>>(url, {
    page, size: 10, ...sort, month: month || undefined, status: status || undefined, meterNo: meterNo || undefined, ...params,
  })

  function changeMeter(newMeterNo: string) {
    setMeterNo(newMeterNo)
    setPage(0)
  }

  const columns: Column<CustomerMeterBillResponse>[] = [
    { header: "Month", cell: (bill) => formatMonth(bill.billingMonth) },
    ...(isCustomer ? [] : [{ header: "Customer", cell: (bill: CustomerMeterBillResponse) => bill.customerName }]),
    { header: "Total", sortField: "totalAmount", cell: (bill) => formatMoney(bill.totalAmount) },
    {
      header: "Actions",
      cell: (bill) => <Button size="sm" variant="outline" aria-label={`Details of bill ${bill.billNumber}`} onClick={() => onOpen(bill.billId)}>Details</Button>,
    },
    { header: "Due", sortField: "dueDate", cell: (bill) => formatDate(bill.dueDate) },
    { header: "Status", cell: (bill) => <StatusBadge status={bill.billStatus} /> },
    { header: "Units", cell: (bill) => formatUnits(bill.unitsConsumed) },
    { header: "Meter", cell: (bill) => bill.meterNumber },
    { header: "Bill number", cell: (bill) => bill.billNumber },
    { header: "Created", sortField: "generatedAt", cell: (bill) => formatDate(bill.generatedAt) },
  ]

  return (
    <>
      <FilterBar>
        {ownMeters ? (
          <FilterSelect label="Meter" value={meterNo} options={ownMeters.map((number) => ({ value: number, label: number }))} onChange={changeMeter} />
        ) : (
          // The backend compares the complete number, and meter numbers have only capital letters
          <SearchInput label="Complete meter number" startText={startMeterNo} onSearch={(text) => changeMeter(text.toUpperCase())} />
        )}
        <FilterSelect label="Month" value={month} options={MONTHS} onChange={(value) => { setMonth(value); setPage(0) }} />
        <FilterSelect label="Status" value={status} options={STATUSES} onChange={(value) => { setStatus(value); setPage(0) }} />
      </FilterBar>
      <div className="space-y-3">
        <DataTable
          columns={columns} rows={data?.data} getRowId={(bill) => bill.billId} error={error} onRetry={() => void refetch()}
          emptyTitle="No bills found" emptyText={emptyText} sort={sort} onSortChange={(newSort) => { setSort(newSort); setPage(0) }}
        />
        {data && !error && <Pagination page={data} onPageChange={setPage} />}
      </div>
    </>
  )
}
