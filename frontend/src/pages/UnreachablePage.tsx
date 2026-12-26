import { useAuth } from "@/auth/AuthContext"
import { FullPageMessage } from "@/components/FullPageMessage"
import { Button } from "@/components/ui/button"

/** The page was opened with a stored session, but the backend does not answer */
export function UnreachablePage() {
  const { checkSession, logout } = useAuth()
  return (
    <FullPageMessage title="The server cannot be reached" text="You are still logged in. Check your connection, or start the backend, and try again.">
      <Button onClick={() => void checkSession()}>Try again</Button>
      <Button variant="outline" onClick={() => void logout()}>Log out</Button>
    </FullPageMessage>
  )
}
