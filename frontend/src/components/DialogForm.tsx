import type { FormEvent, ReactNode } from "react"
import { Message } from "@/components/Message"
import { SubmitButton } from "@/components/SubmitButton"
import { Button } from "@/components/ui/button"

type DialogFormProps = {
  onSubmit: (event: FormEvent) => Promise<void>
  onCancel: () => void
  isSubmitting: boolean
  submitLabel: string
  /** Message above the fields, from errors.root of React Hook Form */
  error?: string
  children: ReactNode
}

/** The common parts of a form in a dialog: message, fields, two buttons */
export function DialogForm({ onSubmit, onCancel, isSubmitting, submitLabel, error, children }: DialogFormProps) {
  return (
    <form noValidate className="space-y-4" onSubmit={(event) => void onSubmit(event)}>
      {error && <Message type="error">{error}</Message>}
      {children}
      <div className="flex justify-end gap-2 pt-2">
        <Button type="button" variant="outline" onClick={onCancel}>Cancel</Button>
        <SubmitButton isSubmitting={isSubmitting}>{submitLabel}</SubmitButton>
      </div>
    </form>
  )
}
