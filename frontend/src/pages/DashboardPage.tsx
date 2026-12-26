import { Link } from "react-router"
import { useCurrentUser } from "@/auth/AuthContext"
import { getPortal, PORTAL_LABEL, PROVIDER_ROLES } from "@/auth/roles"
import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { UserDetails } from "@/components/UserDetails"
import { AdministrationOverview } from "@/features/dashboard/AdministrationOverview"
import { BillerOverview } from "@/features/dashboard/BillerOverview"
import { CountCard } from "@/features/dashboard/CountCard"
import { COUNTS } from "@/features/dashboard/counts"
import { CustomerOverview } from "@/features/dashboard/CustomerOverview"
import { CustomersOverview } from "@/features/dashboard/CustomersOverview"
import { NumberGrid } from "@/features/dashboard/DashboardParts"
import { ProviderOverview } from "@/features/dashboard/ProviderOverview"
import { TechnicianOverview } from "@/features/dashboard/TechnicianOverview"
import { getHomePath, getNavigation } from "@/routes/navigation"

/** One dashboard for all roles. Numbers, overview and links depend on the role. Everything comes from the backend. */
export function DashboardPage() {
  const user = useCurrentUser()
  const portal = getPortal(user.role)
  const counts = COUNTS.filter((count) => count.roles.includes(user.role))
  const pages = getNavigation(user).filter((item) => item.path !== getHomePath(user))

  return (
    <>
      <PageHeader title={user.fullName ? `Welcome, ${user.fullName}` : "Welcome"} description={user.providerName ?? PORTAL_LABEL[portal]} />
      <div className="space-y-6">
        {!user.fullName && <Message type="info">Your name is missing. You can enter it on your profile page.</Message>}
        {counts.length > 0 && <NumberGrid>{counts.map((count) => <CountCard key={count.label} count={count} />)}</NumberGrid>}
        {portal === "administration" && <AdministrationOverview />}
        {user.role === "CRM_AGENT" && <CustomersOverview />}
        {user.role === "TECHNICIAN" && <TechnicianOverview />}
        {user.role === "BILLER" && <BillerOverview />}
        {user.role === "CUSTOMER" && <CustomerOverview />}
        {PROVIDER_ROLES.includes(user.role) && <ProviderOverview />}
        <div className="grid items-start gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader><CardTitle>Your pages</CardTitle></CardHeader>
            <CardContent>
              <ul className="-mx-2">
                {pages.map(({ path, label, description, icon: Icon }) => (
                  <li key={path}>
                    <Link to={path} className="hover:bg-accent focus-visible:ring-ring/50 flex gap-3 rounded-md px-2 py-2.5 outline-none focus-visible:ring-[3px]">
                      <Icon className="text-primary mt-0.5 size-4.5 shrink-0" aria-hidden />
                      <span>
                        <span className="block text-sm font-medium">{label}</span>
                        <span className="text-muted-foreground block text-sm">{description}</span>
                      </span>
                    </Link>
                  </li>
                ))}
              </ul>
            </CardContent>
          </Card>
          <Card>
            <CardHeader><CardTitle>Your account</CardTitle></CardHeader>
            <CardContent><UserDetails user={user} /></CardContent>
          </Card>
        </div>
      </div>
    </>
  )
}
