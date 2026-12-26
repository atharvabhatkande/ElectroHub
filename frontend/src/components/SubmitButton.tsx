import type { ComponentProps } from "react"
import { Spinner } from "@/components/Spinner"
import { Button } from "@/components/ui/button"

/** Button of a form. It is disabled while the request runs, so nobody sends the form twice. */
export function SubmitButton({ isSubmitting, children, ...buttonProps }: ComponentProps<typeof Button> & { isSubmitting: boolean }) {
  return (
    <Button type="submit" disabled={isSubmitting} {...buttonProps}>
      {isSubmitting && <Spinner />}
      {children}
    </Button>
  )
}
