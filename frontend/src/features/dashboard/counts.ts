import { ADMINISTRATION_ROLES, HEAD_ROLES, MANAGEMENT_ROLES, PROVIDER_ADMIN_ROLES, PROVIDER_ROLES, type Role } from "@/auth/roles"

export type Count = {
  label: string
  /** The page that shows the same records */
  path: string
  url: string
  params?: Record<string, string>
}

/** The backend has no statistics. Every list tells how many records exist, so a card asks for one record and shows the total. */
export const COUNTS: (Count & { roles: Role[] })[] = [
  { label: "Providers", path: "/providers", url: "/platform/tenant/page/0", roles: [...MANAGEMENT_ROLES, "SALES"] },
  { label: "Active providers", path: "/providers", url: "/platform/providers", roles: MANAGEMENT_ROLES },
  { label: "Portfolios", path: "/portfolios", url: "/platform/portfolio", roles: [...MANAGEMENT_ROLES, "SALES"] },
  { label: "Staff", path: "/staff", url: "/platform/staff", roles: [...MANAGEMENT_ROLES, ...HEAD_ROLES] },
  { label: "States", path: "/locations", url: "/platform/state", roles: MANAGEMENT_ROLES },
  { label: "Districts", path: "/locations", url: "/platform/district", roles: ["STATE_HEAD"] },
  { label: "Cities", path: "/locations", url: "/platform/city", roles: [...MANAGEMENT_ROLES, "STATE_HEAD", "DISTRICT_HEAD"] },
  { label: "Areas", path: "/locations", url: "/platform/area", roles: [...MANAGEMENT_ROLES, ...HEAD_ROLES] },
  { label: "Service areas", path: "/service-areas", url: "/platform/service-area", roles: HEAD_ROLES },
  { label: "Invitations not yet accepted", path: "/invitations", url: "/platform/invite", roles: [...ADMINISTRATION_ROLES, "CRM_AGENT"] },
  { label: "Customers", path: "/provider/customers", url: "/tenant/customer", roles: PROVIDER_ROLES },
  { label: "Bills", path: "/provider/bills", url: "/tenant/bill", roles: PROVIDER_ROLES },
  { label: "Staff", path: "/provider/staff", url: "/tenant/staff", roles: PROVIDER_ADMIN_ROLES },
  { label: "Call centres", path: "/provider/call-centres", url: "/tenant/bpo", roles: PROVIDER_ADMIN_ROLES },
]
