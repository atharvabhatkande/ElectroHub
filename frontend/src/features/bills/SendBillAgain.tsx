import { useState } from "react"
import { toast } from "sonner"
import { sendData } from "@/api/client"
import { ConfirmDialog } from "@/components/Dialogs"
import { Button } from "@/components/ui/button"
import type { SingleResponse } from "@/types/api"

/** Sends the email of a bill again. The bill itself does not change, so no list must be loaded again. */
export function SendBillAgain({ billId, tenantId }: { billId: string; tenantId: string }) {
  const [isAsking, setIsAsking] = useState(false)

  async function send() {
    await sendData<SingleResponse>("post", `/platform/biller/bills/${encodeURIComponent(billId)}/email?tenantId=${tenantId}`, {})
    // The answer means that the mail server took the email. Nobody can know here if it arrives.
    toast.success("The email was handed to the mail server")
  }

  return (
    <>
      <Button variant="outline" onClick={() => setIsAsking(true)}>Send again</Button>
      <ConfirmDialog
        title="Send this bill again?" text="The customer gets the same bill by email once more." confirmLabel="Send email" isDestructive={false}
        isOpen={isAsking} onClose={() => setIsAsking(false)} onConfirm={send}
      />
    </>
  )
}
