import { zodResolver } from "@hookform/resolvers/zod"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { Link, useNavigate } from "react-router"
import { z } from "zod"
import { ApiError, getErrorMessage } from "@/api/apiError"
import { register as registerAccount, type RegistrationKind } from "@/api/authApi"
import { useAuth } from "@/auth/AuthContext"
import { PasswordField, TextField } from "@/components/FormFields"
import { Message } from "@/components/Message"
import { SubmitButton } from "@/components/SubmitButton"
import { Button } from "@/components/ui/button"
import { AuthLayout } from "@/layouts/AuthLayout"
import { emailSchema, fullNameSchema, organisationIdSchema, showFieldErrors } from "@/lib/validation"
import type { LoginLocationState } from "@/pages/LoginPage"

const fields = z.object({
  organisationId: z.string(),
  email: emailSchema,
  code: z.string().trim().min(1, "Enter the code from your invitation email"),
  fullName: fullNameSchema,
  password: z.string().min(6, "Use at least 6 characters"),
  repeatedPassword: z.string(),
})
const hasEqualPasswords = (form: z.infer<typeof fields>) => form.password === form.repeatedPassword
const notEqual = { path: ["repeatedPassword"], message: "The passwords are not the same" }
const platformSchema = fields.refine(hasEqualPasswords, notEqual)
const tenantSchema = fields.extend({ organisationId: organisationIdSchema }).refine(hasEqualPasswords, notEqual)
type RegisterForm = z.infer<typeof fields>

const DESCRIPTION: Record<RegistrationKind, string> = {
  platform: "For customers and staff of the service company",
  staff: "For staff of an electricity provider",
  poc: "For the contact person of a new electricity provider",
}

function getRegistrationErrorMessage(error: unknown) {
  if (!(error instanceof ApiError)) return getErrorMessage(error)
  if (error.status === 409) return "There is already an account with this email. The invitation may have been used. Please log in."
  if (error.status === 401) {
    // The backend gives the same answer for a wrong, an expired and a used code
    return error.message === "Unauthorized"
      ? "This organisation ID does not belong to the invitation, or the provider is not active."
      : "This invitation is not valid. Check the email address and the code. The code works once and for 50 minutes. If it is too old, ask for a new invitation."
  }
  return error.message
}

export function RegisterPage({ kind }: { kind: RegistrationKind }) {
  const { state, logout } = useAuth()
  const navigate = useNavigate()
  const [error, setError] = useState<string>()
  const isTenant = kind !== "platform"
  const loginPath = isTenant ? "/tenant/login" : "/login"

  const { register, handleSubmit, setError: setFieldError, formState } = useForm<RegisterForm>({
    resolver: zodResolver(isTenant ? tenantSchema : platformSchema),
    defaultValues: { organisationId: "", email: "", code: "", fullName: "", password: "", repeatedPassword: "" },
  })
  const { errors, isSubmitting } = formState

  if (state.status === "loggedIn") {
    return (
      <AuthLayout title="You are already logged in" description={`As ${state.user.email}`}>
        <p className="mb-4 text-sm">An invitation creates a new account. Log out first if it is for another person.</p>
        <div className="flex gap-2">
          <Button onClick={() => void logout()}>Log out</Button>
          <Button variant="outline" asChild><Link to="/">Go to my dashboard</Link></Button>
        </div>
      </AuthLayout>
    )
  }

  async function submit(form: RegisterForm) {
    setError(undefined)
    try {
      await registerAccount(kind, isTenant ? form.organisationId : null, {
        username: form.email, code: form.code, fullName: form.fullName, password: form.password,
      })
    } catch (e) {
      if (!showFieldErrors(e, setFieldError, ["code", "fullName", "password"])) setError(getRegistrationErrorMessage(e))
      return
    }
    const loginState: LoginLocationState = { hasRegistered: true, email: form.email, organisationId: isTenant ? form.organisationId : undefined }
    await navigate(loginPath, { replace: true, state: loginState })
  }

  return (
    <AuthLayout title="Create your account" description={DESCRIPTION[kind]}>
      <form noValidate className="space-y-4" onSubmit={(event) => void handleSubmit(submit)(event)}>
        {error && <Message type="error">{error}</Message>}
        {isTenant && (
          <TextField
            label="Organisation ID" autoComplete="off" spellCheck={false} error={errors.organisationId?.message}
            hint="The “Tenant Id” from your invitation email" {...register("organisationId")}
          />
        )}
        <TextField
          label="Email" type="email" autoComplete="username" hint="The address that received the invitation"
          error={errors.email?.message} {...register("email")}
        />
        <TextField label="Invitation code" autoComplete="off" spellCheck={false} error={errors.code?.message} {...register("code")} />
        <TextField label="Full name" autoComplete="name" error={errors.fullName?.message} {...register("fullName")} />
        <PasswordField label="Password" autoComplete="new-password" hint="At least 6 characters" error={errors.password?.message} {...register("password")} />
        <PasswordField label="Repeat password" autoComplete="new-password" error={errors.repeatedPassword?.message} {...register("repeatedPassword")} />
        <SubmitButton isSubmitting={isSubmitting} className="w-full">Create account</SubmitButton>
      </form>
      <p className="text-muted-foreground mt-6 border-t pt-5 text-sm">
        Do you already have an account?{" "}
        <Link to={loginPath} className="text-primary font-medium underline-offset-4 hover:underline">Log in</Link>
      </p>
    </AuthLayout>
  )
}
