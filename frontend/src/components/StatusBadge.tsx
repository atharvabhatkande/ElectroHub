import { Badge } from "@/components/ui/badge"
import type { BillingStatus, ComplaintStatus, ConnectionRequestStatus, CustomerMeterStatus, InvitationStatus, MeterConnectionStatus } from "@/types/api"

type Status =
  | ComplaintStatus | MeterConnectionStatus | ConnectionRequestStatus | CustomerMeterStatus | BillingStatus | InvitationStatus
  | "ENABLED" | "DISABLED" | "INACTIVE" | "BILLED" | "NOT_BILLED"

const COLOURS = {
  green: "border-success/35 bg-success/10 text-success",
  amber: "border-warning/35 bg-warning/10 text-warning",
  red: "border-destructive/35 bg-destructive/10 text-destructive",
  blue: "border-primary/30 bg-primary/10 text-primary",
  grey: "border-border bg-muted text-muted-foreground",
}

const COLOUR_OF_STATUS: Record<Status, keyof typeof COLOURS> = {
  ACTIVE: "green", ENABLED: "green", INSTALLED: "green", COMPLETED: "green", RESOLVED: "green", PAID: "green", FIXED: "green", BILLED: "green",
  PENDING: "amber", DUE: "amber", FAULTY: "amber", NOT_BILLED: "amber",
  ESCALATED: "red", DISABLED: "red", CANCELLED: "red",
  ASSIGNED: "blue", IN_PROGRESS: "blue",
  EXPIRED: "grey", INACTIVE: "grey", CLOSED: "grey",
}

/** The text is always visible, so nobody depends on the colour alone */
export function StatusBadge({ status }: { status: Status }) {
  const text = status.replaceAll("_", " ").toLowerCase()
  return (
    <Badge variant="outline" className={COLOURS[COLOUR_OF_STATUS[status]]}>
      {text[0].toUpperCase() + text.slice(1)}
    </Badge>
  )
}
