import { Link } from "react-router"
import { useCurrentUser } from "@/auth/AuthContext"
import { getRoleLabel } from "@/auth/roles"
import { FullPageMessage } from "@/components/FullPageMessage"
import { Button } from "@/components/ui/button"
import { getHomePath } from "@/routes/navigation"

export function ForbiddenPage() {
  const user = useCurrentUser()
  return (
    <FullPageMessage title="Access denied" text={`This page is not available for the role “${getRoleLabel(user.role)}”.`}>
      <Button asChild><Link to={getHomePath(user)}>Go to my dashboard</Link></Button>
    </FullPageMessage>
  )
}
