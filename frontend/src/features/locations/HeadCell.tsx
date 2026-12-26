import { useCurrentUser } from "@/auth/AuthContext"
import type { Role } from "@/auth/roles"

/** Until an invited head has registered, the backend enters the person who created the location */
export function HeadCell({ email, headRole }: { email: string; headRole: Role }) {
  const user = useCurrentUser()
  if (email !== user.email || user.role === headRole) return email
  return <>You <span className="text-muted-foreground">(until a head is registered)</span></>
}
