import type { LoginKind } from "@/auth/session"
import type { CurrentUserResponse, PlatformRole, TenantRole } from "@/types/api"

/** The highest role of a person. Role "POC" exists only on the provider side: nobody logs in to the platform as POC. */
export type Role = PlatformRole | TenantRole

export type CurrentUser = Omit<CurrentUserResponse, "role"> & { role: Role; kind: LoginKind }

export type Portal = "administration" | "field" | "customer" | "provider"

export const MANAGEMENT_ROLES: Role[] = ["SUPER_ADMIN", "MANAGEMENT"]
export const HEAD_ROLES: Role[] = ["STATE_HEAD", "DISTRICT_HEAD", "CITY_HEAD"]
export const ADMINISTRATION_ROLES: Role[] = [...MANAGEMENT_ROLES, "SALES", ...HEAD_ROLES]
export const FIELD_ROLES: Role[] = ["CRM_AGENT", "TECHNICIAN", "BILLER"]
export const PLATFORM_ROLES: Role[] = [...ADMINISTRATION_ROLES, ...FIELD_ROLES, "CUSTOMER"]
export const PROVIDER_ADMIN_ROLES: Role[] = ["POC", "OPERATIONAL_HEAD"]
export const CALL_CENTRE_ROLES: Role[] = ["HIGHER_MANAGER", "MANAGER", "PERSONNEL"]
export const PROVIDER_ROLES: Role[] = [...PROVIDER_ADMIN_ROLES, ...CALL_CENTRE_ROLES]

export const PORTAL_LABEL: Record<Portal, string> = {
  administration: "Administration",
  field: "Field operations",
  customer: "Customer portal",
  provider: "Provider portal",
}

export function getPortal(role: Role): Portal {
  if (ADMINISTRATION_ROLES.includes(role)) return "administration"
  if (FIELD_ROLES.includes(role)) return "field"
  if (role === "CUSTOMER") return "customer"
  return "provider"
}

/** The lists above are ordered from the highest to the lowest role, like the numbers in RoleType of the backend */
export function isMoreSenior(role: Role, other: Role) {
  const order = PROVIDER_ROLES.includes(role) ? PROVIDER_ROLES : PLATFORM_ROLES
  return order.includes(other) && order.indexOf(role) < order.indexOf(other)
}

/** A complaint waits at a level (handlerRole). This level and everybody above may act, like findForHandling in ComplaintService of the backend. */
export function hasLevel(role: Role, level: Role) {
  return role === level || isMoreSenior(role, level)
}

/** The same rules as checkInviteAuthority in the two invitation services of the backend */
export function getInvitableRoles(role: Role): Role[] {
  if (role === "CRM_AGENT") return ["CUSTOMER"]
  const lowerRoles = (PROVIDER_ROLES.includes(role) ? PROVIDER_ROLES : PLATFORM_ROLES).filter((other) => isMoreSenior(role, other))
  const mayInvitePoc = MANAGEMENT_ROLES.includes(role) || role === "SALES"
  return mayInvitePoc ? [...lowerRoles, "POC"] : lowerRoles
}

/** "STATE_HEAD" becomes "State head" */
export function getRoleLabel(role: Role) {
  if (role === "POC") return "Point of contact"
  if (role === "CRM_AGENT") return "CRM agent"
  const text = role.replaceAll("_", " ").toLowerCase()
  return text[0].toUpperCase() + text.slice(1)
}
