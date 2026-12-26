import { zodResolver } from "@hookform/resolvers/zod"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { toast } from "sonner"
import { z } from "zod"
import { getErrorMessage } from "@/api/apiError"
import { useAuth, useCurrentUser } from "@/auth/AuthContext"
import { TextField } from "@/components/FormFields"
import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { SubmitButton } from "@/components/SubmitButton"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { UserDetails } from "@/components/UserDetails"
import { fullNameSchema, showFieldErrors } from "@/lib/validation"

const schema = z.object({ fullName: fullNameSchema })
type NameForm = z.infer<typeof schema>

export function ProfilePage() {
  const { changeName } = useAuth()
  const user = useCurrentUser()
  const [error, setError] = useState<string>()
  const { register, handleSubmit, reset, setError: setFieldError, formState } = useForm<NameForm>({
    resolver: zodResolver(schema),
    defaultValues: { fullName: user.fullName ?? "" },
  })

  async function submit({ fullName }: NameForm) {
    setError(undefined)
    try {
      await changeName(fullName)
      reset({ fullName })
      toast.success("Your name was saved")
    } catch (e) {
      if (!showFieldErrors(e, setFieldError, ["fullName"])) setError(getErrorMessage(e))
    }
  }

  return (
    <>
      <PageHeader title="My profile" description="Your account in this application" />
      <div className="grid items-start gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader><CardTitle>Account</CardTitle></CardHeader>
          <CardContent><UserDetails user={user} /></CardContent>
        </Card>
        <Card>
          <CardHeader><CardTitle>Change your name</CardTitle></CardHeader>
          <CardContent>
            <form noValidate className="space-y-4" onSubmit={(event) => void handleSubmit(submit)(event)}>
              {error && <Message type="error">{error}</Message>}
              <TextField label="Full name" autoComplete="name" error={formState.errors.fullName?.message} {...register("fullName")} />
              <SubmitButton isSubmitting={formState.isSubmitting}>Save name</SubmitButton>
            </form>
          </CardContent>
        </Card>
      </div>
    </>
  )
}
