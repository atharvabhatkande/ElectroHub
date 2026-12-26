import type { ReactNode } from "react"
import { Navigate, Outlet, useLocation } from "react-router"
import { useAuth, useCurrentUser } from "@/auth/AuthContext"
import type { Role } from "@/auth/roles"
import { FullPageSpinner } from "@/components/Spinner"
import { ForbiddenPage } from "@/pages/ForbiddenPage"
import { UnreachablePage } from "@/pages/UnreachablePage"
import { getLoginPath } from "@/routes/navigation"

/**
 * Lets only logged-in users pass. <Outlet /> is the place where React Router shows the page itself.
 * This is for convenience. The real protection is the backend, which checks every request again.
 */
export function ProtectedRoute() {
  const { state } = useAuth()
  const { pathname } = useLocation()

  if (state.status === "checking") return <FullPageSpinner text="Checking your session" />
  if (state.status === "unreachable") return <UnreachablePage />
  if (state.status === "loggedOut") {
    // After an own logout the next person should not land on the page of the previous one
    const wantedPath = state.reason === "logout" ? undefined : pathname
    return <Navigate to={getLoginPath(pathname)} replace state={{ wantedPath }} />
  }
  return <Outlet />
}

/** Shows the page only to the given roles, also if somebody types the address */
export function RequireRole({ roles, children }: { roles: Role[]; children: ReactNode }) {
  const user = useCurrentUser()
  return roles.includes(user.role) ? children : <ForbiddenPage />
}
