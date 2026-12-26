import { useState, type ReactNode } from "react"
import { getErrorMessage } from "@/api/apiError"
import { Message } from "@/components/Message"
import { Spinner } from "@/components/Spinner"
import { AlertDialog, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle } from "@/components/ui/alert-dialog"
import { Button } from "@/components/ui/button"
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog"

type ModalProps = { title: string; description?: string; isOpen: boolean; onClose: () => void; children: ReactNode }

/** A window above the page, usually with a form */
export function Modal({ title, description, isOpen, onClose, children }: ModalProps) {
  return (
    <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[90svh] overflow-y-auto" {...(description ? {} : { "aria-describedby": undefined })}>
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          {description && <DialogDescription>{description}</DialogDescription>}
        </DialogHeader>
        {children}
      </DialogContent>
    </Dialog>
  )
}

type ConfirmDialogProps = {
  title: string
  text: string
  confirmLabel: string
  /** Red button, for something that takes a right or access away */
  isDestructive?: boolean
  isOpen: boolean
  onClose: () => void
  /** The dialog closes when this is done. If it fails, the dialog stays open and shows the message. */
  onConfirm: () => Promise<void>
}

/** Ask before something important, for example before an account is disabled */
export function ConfirmDialog({ title, text, confirmLabel, isDestructive = true, isOpen, onClose, onConfirm }: ConfirmDialogProps) {
  const [isRunning, setIsRunning] = useState(false)
  const [error, setError] = useState<string>()

  function close() {
    setError(undefined)
    onClose()
  }

  async function confirm() {
    setIsRunning(true)
    try {
      await onConfirm()
      close()
    } catch (e) {
      setError(getErrorMessage(e))
    } finally {
      setIsRunning(false)
    }
  }

  return (
    <AlertDialog open={isOpen} onOpenChange={(open) => !open && !isRunning && close()}>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{title}</AlertDialogTitle>
          <AlertDialogDescription>{text}</AlertDialogDescription>
        </AlertDialogHeader>
        {error && <Message type="error">{error}</Message>}
        <AlertDialogFooter>
          <AlertDialogCancel disabled={isRunning}>Cancel</AlertDialogCancel>
          <Button variant={isDestructive ? "destructive" : "default"} disabled={isRunning} onClick={() => void confirm()}>
            {isRunning && <Spinner />}
            {confirmLabel}
          </Button>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
