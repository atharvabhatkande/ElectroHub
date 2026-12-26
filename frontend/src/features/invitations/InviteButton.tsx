import { MailPlus } from "lucide-react"
import { useState } from "react"
import { Button } from "@/components/ui/button"
import { InviteDialog } from "@/features/invitations/InviteDialog"

export function InviteButton() {
  const [isOpen, setIsOpen] = useState(false)
  return (
    <>
      <Button onClick={() => setIsOpen(true)}><MailPlus /> Invite somebody</Button>
      {isOpen && <InviteDialog onClose={() => setIsOpen(false)} />}
    </>
  )
}
