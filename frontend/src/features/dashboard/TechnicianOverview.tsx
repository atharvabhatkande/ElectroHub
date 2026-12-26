import { useCurrentUser } from "@/auth/AuthContext"
import { StatusBadge } from "@/components/StatusBadge"
import { isWorkOpen } from "@/features/complaints/complaintRules"
import { getAddressText } from "@/features/customers/CustomerDetails"
import { NumberCard } from "@/features/dashboard/CountCard"
import { DashboardCard, LinkList, NumberGrid, type LinkItem } from "@/features/dashboard/DashboardParts"
import { ProviderChoice } from "@/features/providers/ProviderChoice"
import { useChosenProvider } from "@/features/providers/useChosenProvider"
import { useAllPages } from "@/hooks/useApiQuery"
import type { ComplaintWorkResponse, CustomerDetailsForInstallation } from "@/types/api"

export function TechnicianOverview() {
  const choice = useChosenProvider({ useFirst: true })
  return (
    <section aria-label="My work">
      <ProviderChoice choice={choice} />
      {choice.provider && <Work key={choice.provider.tenantId} tenantId={choice.provider.tenantId} />}
    </section>
  )
}

function Work({ tenantId }: { tenantId: string }) {
  const user = useCurrentUser()
  const installations = useAllPages<CustomerDetailsForInstallation>(`/platform/technician/${user.id}`, { tenantId })
  const complaints = useAllPages<ComplaintWorkResponse>("/platform/technician/complaints", { tenantId, name: "id", sortDirection: "desc" })
  const openInstallations = installations.data?.filter(({ requestStatus }) => requestStatus === "ASSIGNED")
  const openComplaints = complaints.data?.filter(({ status }) => isWorkOpen(status))
  const installationPath = `/my-installations?provider=${tenantId}`
  const complaintPath = `/my-complaints?provider=${tenantId}`

  const openWork: LinkItem[] = [
    ...(openComplaints ?? []).map((job) => ({
      id: `complaint ${job.complaintId}`, path: complaintPath, title: `Fix: ${job.description}`, text: `${job.customerName}, ${getAddressText(job.address)}`, status: <StatusBadge status={job.status} />,
    })),
    ...(openInstallations ?? []).map((job) => ({
      id: `installation ${job.meterConnectionRequestId}`, path: installationPath, title: `Install: ${job.meterType}`, text: `${job.customerName}, ${getAddressText(job.address)}`,
      status: <StatusBadge status={job.requestStatus} />,
    })),
  ]

  return (
    <div className="space-y-6">
      <NumberGrid>
        <NumberCard label="Meters to install" path={installationPath} value={openInstallations?.length} error={installations.error} />
        <NumberCard label="Installed meters" path={installationPath} value={installations.data && installations.data.length - openInstallations!.length} error={installations.error} />
        <NumberCard label="Problems to fix" path={complaintPath} value={openComplaints?.length} error={complaints.error} />
        <NumberCard label="Finished or handed over" path={complaintPath} value={complaints.data && complaints.data.length - openComplaints!.length} error={complaints.error} />
      </NumberGrid>
      <DashboardCard
        title="Open work" error={installations.error ?? complaints.error} onRetry={() => { void installations.refetch(); void complaints.refetch() }}
        isLoading={!installations.data || !complaints.data} emptyText={openWork.length === 0 && "Nothing to do at this provider. Also check your other providers."}
      >
        <LinkList items={openWork.slice(0, 6)} />
        {openWork.length > 6 && <p className="text-muted-foreground mt-2 text-sm">And {openWork.length - 6} more</p>}
      </DashboardCard>
    </div>
  )
}
