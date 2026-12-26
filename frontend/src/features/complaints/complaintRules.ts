import { hasLevel, type Role } from "@/auth/roles"
import type { ComplaintResponse, ComplaintStatus } from "@/types/api"

/** What each status means, in words for everybody */
export const STATUS_TEXT: Record<ComplaintStatus, string> = {
  PENDING: "The complaint was received. Nobody has been sent yet.",
  ASSIGNED: "A technician was chosen and will visit the meter.",
  IN_PROGRESS: "The technician is working on the problem.",
  FIXED: "The technician reports that the problem is fixed. The provider checks this and closes the complaint.",
  ESCALATED: "A more senior person at the provider has taken over.",
  RESOLVED: "The complaint is closed.",
}

export const COMPLAINT_STATUSES: { value: ComplaintStatus; label: string }[] = [
  { value: "PENDING", label: "Pending" },
  { value: "ASSIGNED", label: "Assigned" },
  { value: "IN_PROGRESS", label: "In progress" },
  { value: "FIXED", label: "Fixed" },
  { value: "ESCALATED", label: "Escalated" },
  { value: "RESOLVED", label: "Resolved" },
]

/** A technician is on the way or at work */
export function isWorkOpen(status: ComplaintStatus) {
  return status === "ASSIGNED" || status === "IN_PROGRESS"
}

/** The same rules as in ComplaintService of the backend. They only decide which buttons are visible. */
export function getComplaintActions({ status, handlerRole }: ComplaintResponse, role: Role) {
  const mayAct = hasLevel(role, handlerRole) && status !== "RESOLVED"
  return {
    canAssign: mayAct,
    canEscalate: mayAct && (status === "PENDING" || status === "FIXED") && handlerRole !== "HIGHER_MANAGER",
    canResolve: mayAct && status === "FIXED",
  }
}
