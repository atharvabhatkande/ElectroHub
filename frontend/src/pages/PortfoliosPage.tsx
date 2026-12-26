import { useState } from "react"
import { useCurrentUser } from "@/auth/AuthContext"
import { MANAGEMENT_ROLES } from "@/auth/roles"
import type { Column } from "@/components/DataTable"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { PageHeader } from "@/components/PageHeader"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { PortfolioDialog } from "@/features/portfolios/PortfolioDialog"
import { useAllPages } from "@/hooks/useApiQuery"
import { containsText } from "@/lib/format"
import type { PortfolioResponse } from "@/types/api"

/** Which sales person looks after which provider. Management changes it, Sales only see their own entries. */
export default function PortfoliosPage() {
  const user = useCurrentUser()
  const isManagement = MANAGEMENT_ROLES.includes(user.role)
  const { data, error, refetch } = useAllPages<PortfolioResponse>("/platform/portfolio", { name: "id", sortDirection: "desc" })
  const [search, setSearch] = useState("")
  const [status, setStatus] = useState("")
  const [isAdding, setIsAdding] = useState(false)
  const [changing, setChanging] = useState<PortfolioResponse>()
  const rows = data?.filter(
    (portfolio) => containsText(search, portfolio.tenantResponse.providerName, portfolio.salesPersonEmail) && (!status || String(portfolio.active) === status),
  )

  const columns: Column<PortfolioResponse>[] = [
    { header: "Provider", cell: (portfolio) => portfolio.tenantResponse.providerName },
    { header: "Sales person", cell: (portfolio) => portfolio.salesPersonEmail },
    { header: "Status", cell: (portfolio) => <StatusBadge status={portfolio.active ? "ACTIVE" : "INACTIVE"} /> },
  ]
  if (isManagement) {
    columns.push({
      header: "Actions",
      cell: (portfolio) => (
        <Button size="sm" variant="outline" aria-label={`Change ${portfolio.tenantResponse.providerName}, ${portfolio.salesPersonEmail}`} onClick={() => setChanging(portfolio)}>Change</Button>
      ),
    })
  }

  return (
    <>
      <PageHeader
        title="Portfolios" description="Which sales person looks after which provider"
        actions={isManagement && <Button onClick={() => setIsAdding(true)}>Assign sales person</Button>}
      />
      <FilterBar>
        <SearchInput label="Search provider or person" onSearch={setSearch} />
        <FilterSelect label="Status" value={status} onChange={setStatus} options={[{ value: "true", label: "Active" }, { value: "false", label: "Inactive" }]} />
      </FilterBar>
      <LocalTable
        key={search + status} columns={columns} rows={rows} getRowId={(portfolio) => portfolio.portfolioId}
        error={error} onRetry={() => void refetch()} emptyTitle="No portfolios"
      />
      {isAdding && <PortfolioDialog onClose={() => setIsAdding(false)} />}
      {changing && <PortfolioDialog portfolio={changing} onClose={() => setChanging(undefined)} />}
    </>
  )
}
