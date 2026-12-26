import { useState } from "react"
import { toast } from "sonner"
import { getErrorMessage } from "@/api/apiError"
import { sendData } from "@/api/client"
import type { Column } from "@/components/DataTable"
import { FilterBar, FilterSelect, SearchInput } from "@/components/Filters"
import { LocalTable } from "@/components/LocalTable"
import { PageHeader } from "@/components/PageHeader"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { isWorkOpen } from "@/features/complaints/complaintRules"
import { NoteDialog } from "@/features/complaints/NoteDialog"
import { getAddressText } from "@/features/customers/CustomerDetails"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import { useAllPages } from "@/hooks/useApiQuery"
import { useSave } from "@/hooks/useSave"
import { containsText } from "@/lib/format"
import type { ComplaintWorkRequest, ComplaintWorkResponse, SingleResponse } from "@/types/api"

/** Technician: problems to fix, and the finished ones. Only the provider can close a complaint. */
export default function MyComplaintsPage() {
  const choice = useChosenProvider()
  const tenantId = choice.provider?.tenantId
  return (
    <>
      <PageHeader title="Complaints" description="Problems that you should fix. The provider closes a complaint after your work." />
      <ProviderChoice choice={choice} />
      {tenantId && <ComplaintsOfProvider key={tenantId} tenantId={tenantId} />}
    </>
  )
}

function ComplaintsOfProvider({ tenantId }: { tenantId: string }) {
  const { data, error, refetch } = useAllPages<ComplaintWorkResponse>("/platform/technician/complaints", { tenantId, name: "id", sortDirection: "desc" })
  const [search, setSearch] = useState("")
  const [show, setShow] = useState("open")
  const [finishing, setFinishing] = useState<ComplaintWorkResponse>()
  const save = useSave(
    ({ complaintId, ...request }: ComplaintWorkRequest & { complaintId: number }) =>
      sendData<SingleResponse>("patch", `/platform/technician/complaints/${complaintId}?tenantId=${tenantId}`, request),
    ["/platform/technician/complaints"],
  )
  const rows = data?.filter(
    (job) =>
      containsText(search, job.customerName, job.meterNo, job.description, getAddressText(job.address)) && (!show || (show === "open") === isWorkOpen(job.status)),
  )

  async function start({ complaintId }: ComplaintWorkResponse) {
    try {
      await save.mutateAsync({ complaintId, status: "IN_PROGRESS" })
      toast.success("The work is started")
    } catch (e) {
      toast.error(getErrorMessage(e))
    }
  }

  // The buttons are in the second column, so they are visible on a phone without scrolling sideways
  const columns: Column<ComplaintWorkResponse>[] = [
    {
      header: "Customer", className: "min-w-44 whitespace-normal",
      cell: (job) => <><span className="font-medium">{job.customerName}</span><span className="text-muted-foreground block text-xs">{getAddressText(job.address)}</span></>,
    },
    {
      header: "Work",
      cell: (job) =>
        isWorkOpen(job.status) ? (
          <span className="flex flex-col gap-2 sm:flex-row">
            {job.status === "ASSIGNED" && <Button size="sm" variant="outline" disabled={save.isPending} aria-label={`Start work for ${job.customerName}`} onClick={() => void start(job)}>Start</Button>}
            <Button size="sm" aria-label={`Report the problem of ${job.customerName} as fixed`} onClick={() => setFinishing(job)}>Fixed</Button>
          </span>
        ) : null,
    },
    { header: "Status", cell: (job) => <StatusBadge status={job.status} /> },
    { header: "Problem", className: "min-w-56 whitespace-normal wrap-anywhere", cell: (job) => job.description },
    { header: "Mobile", cell: (job) => <a className="underline" href={`tel:${job.customerMobileNo}`}>{job.customerMobileNo}</a> },
    { header: "Meter", cell: (job) => job.meterNo },
  ]

  return (
    <>
      <FilterBar>
        <SearchInput label="Search customer, address or problem" onSearch={setSearch} />
        <FilterSelect label="Work" value={show} onChange={setShow} options={[{ value: "open", label: "To do" }, { value: "done", label: "Finished or handed over" }]} />
      </FilterBar>
      <LocalTable
        key={search + show} columns={columns} rows={rows} getRowId={(job) => job.complaintId} error={error} onRetry={() => void refetch()}
        emptyTitle={show === "open" ? "Nothing to fix" : "No complaints"} emptyText="The call centre of a provider sends you to customers. Also check your other providers."
      />
      {finishing && (
        <NoteDialog
          title={`Is the problem of ${finishing.customerName} fixed?`} description="The call centre asks the customer and then closes the complaint."
          label="What did you do?" hint="The call centre reads this note." submitLabel="Report as fixed" onClose={() => setFinishing(undefined)}
          onSave={async (note) => {
            await save.mutateAsync({ complaintId: finishing.complaintId, status: "FIXED", note })
            toast.success("Reported as fixed")
          }}
        />
      )}
    </>
  )
}
