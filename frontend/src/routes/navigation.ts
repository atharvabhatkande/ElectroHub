import {
  BriefcaseBusiness, Building2, ClipboardList, Contact, FileText, Gauge, Headset, LayoutDashboard, MailPlus, MapPinned, MessageSquareWarning, Network,
  Receipt, Scale, SlidersHorizontal, Users, Wrench, type LucideIcon,
} from "lucide-react"
import {
  ADMINISTRATION_ROLES, HEAD_ROLES, MANAGEMENT_ROLES, PLATFORM_ROLES, PROVIDER_ADMIN_ROLES, PROVIDER_ROLES, type CurrentUser, type Role,
} from "@/auth/roles"

export type NavigationItem = {
  path: string
  label: string
  icon: LucideIcon
  /** The menu shows the page only to these roles, and AppRoutes refuses everybody else */
  roles: Role[]
  description: string
}

/**
 * The only list of pages: the menu, the routes and the access check are made from it.
 * Pages of provider staff start with /provider. That is how we know which login page belongs to an address.
 */
export const NAVIGATION: NavigationItem[] = [
  // Platform
  { path: "/dashboard", label: "Dashboard", icon: LayoutDashboard, roles: PLATFORM_ROLES, description: "Overview of your work" },
  { path: "/installations", label: "Installations", icon: ClipboardList, roles: ["CITY_HEAD"], description: "Send technicians to new meter connections" },
  { path: "/providers", label: "Providers", icon: Building2, roles: [...MANAGEMENT_ROLES, "SALES"], description: "Electricity providers, their status and contact person" },
  { path: "/portfolios", label: "Portfolios", icon: BriefcaseBusiness, roles: [...MANAGEMENT_ROLES, "SALES"], description: "Which sales person looks after which provider" },
  { path: "/invoices", label: "Provider invoices", icon: FileText, roles: MANAGEMENT_ROLES, description: "Invoices to the electricity providers" },
  { path: "/locations", label: "Locations", icon: MapPinned, roles: [...MANAGEMENT_ROLES, ...HEAD_ROLES], description: "States, districts, cities, areas and their heads" },
  { path: "/service-areas", label: "Service areas", icon: Network, roles: [...MANAGEMENT_ROLES, ...HEAD_ROLES], description: "Which technician or biller works in which area" },
  { path: "/staff", label: "Staff", icon: Users, roles: [...MANAGEMENT_ROLES, ...HEAD_ROLES], description: "People of the service company" },
  { path: "/customers", label: "Customers", icon: Contact, roles: [...ADMINISTRATION_ROLES, "CRM_AGENT"], description: "Register customers and request meter connections" },
  { path: "/compare-providers", label: "Compare providers", icon: Scale, roles: ["CRM_AGENT"], description: "Rates and fixed charges of the providers" },
  { path: "/invitations", label: "Invitations", icon: MailPlus, roles: [...ADMINISTRATION_ROLES, "CRM_AGENT"], description: "Invite people and see open invitations" },
  { path: "/my-installations", label: "Installations", icon: Wrench, roles: ["TECHNICIAN"], description: "Meters that you should install" },
  { path: "/my-complaints", label: "Complaints", icon: MessageSquareWarning, roles: ["TECHNICIAN"], description: "Problems that you should fix" },
  { path: "/meters", label: "Meters and readings", icon: Gauge, roles: ["BILLER"], description: "Enter readings and photos, create bills" },
  { path: "/bills", label: "Bills", icon: Receipt, roles: ["BILLER"], description: "Electricity bills of your areas" },
  { path: "/customer/meters", label: "My meters", icon: Gauge, roles: ["CUSTOMER"], description: "Your installed meters" },
  { path: "/customer/bills", label: "My bills", icon: Receipt, roles: ["CUSTOMER"], description: "Your electricity bills" },
  { path: "/customer/complaints", label: "My complaints", icon: MessageSquareWarning, roles: ["CUSTOMER"], description: "Report a problem and follow it" },
  // Provider staff
  { path: "/provider/dashboard", label: "Dashboard", icon: LayoutDashboard, roles: PROVIDER_ROLES, description: "Overview of your work" },
  { path: "/provider/complaints", label: "Complaints", icon: MessageSquareWarning, roles: PROVIDER_ROLES, description: "Send technicians, escalate and resolve" },
  { path: "/provider/customers", label: "Customers", icon: Contact, roles: PROVIDER_ROLES, description: "Customers, their addresses and connections" },
  { path: "/provider/bills", label: "Bills", icon: Receipt, roles: PROVIDER_ROLES, description: "Electricity bills of the customers" },
  { path: "/provider/meter-types", label: "Meter types", icon: SlidersHorizontal, roles: PROVIDER_ADMIN_ROLES, description: "Rates, fixed charges and photo rules" },
  { path: "/provider/locations", label: "Locations", icon: MapPinned, roles: PROVIDER_ADMIN_ROLES, description: "States, districts, cities and areas" },
  { path: "/provider/call-centres", label: "Call centres", icon: Headset, roles: PROVIDER_ADMIN_ROLES, description: "One call centre per state and the areas of its staff" },
  { path: "/provider/staff", label: "Staff", icon: Users, roles: PROVIDER_ADMIN_ROLES, description: "People of your organisation" },
  { path: "/provider/invitations", label: "Invitations", icon: MailPlus, roles: PROVIDER_ADMIN_ROLES, description: "Invite people and see open invitations" },
]

export function getNavigation(user: CurrentUser) {
  return NAVIGATION.filter((item) => item.roles.includes(user.role))
}

export function isProviderPath(path: string) {
  return path.startsWith("/provider/")
}

export function getLoginPath(path: string) {
  return isProviderPath(path) ? "/tenant/login" : "/login"
}

export function getHomePath(user: CurrentUser) {
  return user.kind === "tenant" ? "/provider/dashboard" : "/dashboard"
}

export function getProfilePath(user: CurrentUser) {
  return user.kind === "tenant" ? "/provider/profile" : "/profile"
}

/** Where to go after the login: the page the person wanted to open, if their role may see it */
export function getStartPath(user: CurrentUser, wantedPath: string | undefined) {
  const mayOpen = wantedPath === getProfilePath(user) || getNavigation(user).some((item) => item.path === wantedPath)
  return wantedPath && mayOpen ? wantedPath : getHomePath(user)
}
