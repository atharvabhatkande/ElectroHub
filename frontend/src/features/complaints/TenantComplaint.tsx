import { useState } from "react"
import { toast } from "sonner"
import { sendData } from "@/api/client"
import { useCurrentUser } from "@/auth/AuthContext"
import { getRoleLabel, hasLevel } from "@/auth/roles"
import type { Column } from "@/components/DataTable"
import { Detail, Details } from "@/components/Details"
import { ConfirmDialog } from "@/components/Dialogs"
import { LocalTable } from "@/components/LocalTable"
import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { ErrorState } from "@/components/States"
import { StatusBadge } from "@/components/StatusBadge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { AssignComplaintDialog } from "@/features/complaints/AssignComplaintDialog"
import { getComplaintActions, isWorkOpen, STATUS_TEXT } from "@/features/complaints/complaintRules"
import { ResolveComplaintDialog } from "@/features/complaints/ResolveComplaintDialog"
import { getAddressText } from "@/features/customers/CustomerDetails"
import { useApiQuery } from "@/hooks/useApiQuery"
import { useSave } from "@/hooks/useSave"
import { formatDateTime } from "@/lib/format"
import type { ComplaintAssignmentResponse, ComplaintDetailsResponse, SingleResponse } from "@/types/api"

const ASSIGNMENT_COLUMNS: Column<ComplaintAssignmentResponse>[] = [
  { header: "Technician", cell: (job) => <>{job.technicianName ?? job.technicianEmail}<span className="text-muted-foreground block text-xs">{job.technicianEmail}</span></> },
  { header: "Sent", cell: (job) => <>{formatDateTime(job.assignedAt)}<span className="text-muted-foreground block text-xs">by {job.assignedBy}</span></> },
  { header: "Fixed", cell: (job) => (job.completedAt ? formatDateTime(job.completedAt) : "No") },
  { header: "Note of the technician", className: "min-w-48 whitespace-normal wrap-anywhere", cell: (job) => job.note ?? "" },
]

/** One complaint for provider staff: assign, escalate, resolve */
export function TenantComplaint({ complaintId, onBack }: { complaintId: string; onBack: () => void }) {
  const user = useCurrentUser()
  const url = `/tenant/complaint/${encodeURIComponent(complaintId)}`
  const { data, error, refetch } = useApiQuery<ComplaintDetailsResponse>(url)
  const [openDialog, setOpenDialog] = useState<"assign" | "escalate" | "resolve">()
  const close = () => setOpenDialog(undefined)
  const escalate = useSave(() => sendData<SingleResponse>("patch", `${url}/escalate`, {}), ["/tenant/complaint"])
  const header = <PageHeader title={`Complaint ${complaintId}`} actions={<Button variant="outline" onClick={onBack}>All complaints</Button>} />

  if (error) return <>{header}<ErrorState error={error} onRetry={() => void refetch()} /></>
  if (!data) return <>{header}<Skeleton className="h-64" /></>

  const { complaint, address, customerMobileNo, assignments } = data
  const { canAssign, canEscalate, canResolve } = getComplaintActions(complaint, user.role)
  const nextLevel = complaint.handlerRole === "PERSONNEL" ? "MANAGER" : "HIGHER_MANAGER"

  return (
    <>
      {header}
      <div className="space-y-4">
        <Card>
          <CardHeader><CardTitle className="flex flex-wrap items-center gap-2">Problem <StatusBadge status={complaint.status} /></CardTitle></CardHeader>
          <CardContent className="space-y-5">
            <p className="text-sm whitespace-pre-line wrap-anywhere">{complaint.description}</p>
            <p className="text-muted-foreground text-sm">{STATUS_TEXT[complaint.status]}</p>
            <Details>
              <Detail label="Created">{formatDateTime(complaint.createdAt)}</Detail>
              <Detail label="Level that must act">{complaint.status === "RESOLVED" ? "None, closed" : getRoleLabel(complaint.handlerRole)}</Detail>
              <Detail label="Technician">{complaint.technicianName ?? "None"}</Detail>
              {complaint.resolvedAt && <Detail label="Closed">{formatDateTime(complaint.resolvedAt)}</Detail>}
              {complaint.resolutionNote && <Detail label="Closing note">{complaint.resolutionNote}</Detail>}
            </Details>
            {complaint.status !== "RESOLVED" && !hasLevel(user.role, complaint.handlerRole) && (
              <Message type="info">This complaint was handed to a {getRoleLabel(complaint.handlerRole).toLowerCase()}. You can read it, but no longer change it.</Message>
            )}
            {canAssign && (
              <div className="flex flex-wrap gap-2">
                {canResolve && <Button onClick={() => setOpenDialog("resolve")}>Resolve</Button>}
                <Button variant={canResolve ? "outline" : "default"} onClick={() => setOpenDialog("assign")}>
                  {isWorkOpen(complaint.status) ? "Change technician" : assignments.length > 0 ? "Send a technician again" : "Send technician"}
                </Button>
                {canEscalate && <Button variant="outline" onClick={() => setOpenDialog("escalate")}>Escalate</Button>}
              </div>
            )}
          </CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>Customer and meter</CardTitle></CardHeader>
          <CardContent>
            <Details>
              <Detail label="Customer">{complaint.customerName}</Detail>
              <Detail label="Mobile"><a className="underline" href={`tel:${customerMobileNo}`}>{customerMobileNo}</a></Detail>
              <Detail label="Address">{getAddressText(address)}</Detail>
              <Detail label="Meter number">{complaint.meterNo}</Detail>
            </Details>
          </CardContent>
        </Card>
        <section aria-labelledby="history" className="space-y-3">
          <h2 id="history" className="font-semibold">Technicians sent</h2>
          <LocalTable columns={ASSIGNMENT_COLUMNS} rows={assignments} getRowId={(job) => job.assignedAt} emptyTitle="Nobody was sent yet" />
        </section>
      </div>
      {openDialog === "assign" && <AssignComplaintDialog complaint={complaint} onClose={close} />}
      {openDialog === "resolve" && <ResolveComplaintDialog complaintId={complaint.complaintId} onClose={close} />}
      <ConfirmDialog
        title={`Hand over to the ${getRoleLabel(nextLevel).toLowerCase()}?`} confirmLabel="Escalate" isDestructive={false} isOpen={openDialog === "escalate"} onClose={close}
        text={`From then on only a ${getRoleLabel(nextLevel).toLowerCase()} or somebody above can act on this complaint. This cannot be undone.`}
        onConfirm={async () => {
          await escalate.mutateAsync(undefined)
          toast.success("The complaint was escalated")
        }}
      />
    </>
  )
}
