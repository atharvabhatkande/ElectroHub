import { Link } from "react-router"
import { FullPageMessage } from "@/components/FullPageMessage"
import { Button } from "@/components/ui/button"
import { usePageTitle } from "@/hooks/usePageTitle"

export function NotFoundPage() {
  usePageTitle("Page not found")
  return (
    <FullPageMessage title="Page not found" text="This address does not exist. Check it, or start again from your dashboard.">
      <Button asChild><Link to="/">Go to the start page</Link></Button>
    </FullPageMessage>
  )
}
