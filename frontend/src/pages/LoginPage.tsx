import { zodResolver } from "@hookform/resolvers/zod"
import { useState } from "react"
import { useForm } from "react-hook-form"
import { Link, Navigate, useLocation } from "react-router"
import { z } from "zod"
import { ApiError, getErrorMessage } from "@/api/apiError"
import { useAuth } from "@/auth/AuthContext"
import { getLastOrganisationId, type LoginKind } from "@/auth/session"
import { PasswordField, TextField } from "@/components/FormFields"
import { Message } from "@/components/Message"
import { FullPageSpinner } from "@/components/Spinner"
import { SubmitButton } from "@/components/SubmitButton"
import { AuthLayout } from "@/layouts/AuthLayout"
import { emailSchema, organisationIdSchema } from "@/lib/validation"
import { getStartPath } from "@/routes/navigation"

const platformSchema = z.object({ organisationId: z.string(), email: emailSchema, password: z.string().min(1, "Enter your password") })
const tenantSchema = platformSchema.extend({ organisationId: organisationIdSchema })
type LoginForm = z.infer<typeof platformSchema>

/** What other pages can tell the login page when they send somebody here */
export type LoginLocationState = { wantedPath?: string; hasRegistered?: boolean; email?: string; organisationId?: string } | null

function getLoginErrorMessage(error: unknown) {
  if (error instanceof ApiError && error.status === 401) {
    // The backend answers "Unauthorized" if the provider is unknown or inactive, and "Bad Credentials" for everything else.
    // It does not say that an account is disabled, because that would tell strangers that the account exists.
    return error.message === "Unauthorized"
      ? "This organisation ID is unknown, or the provider is not active."
      : "The email or password is wrong, or the account is disabled."
  }
  return getErrorMessage(error)
}

/** Both logins look the same. Provider staff also enter the ID of their organisation. */
export function LoginPage({ kind }: { kind: LoginKind }) {
  const { state, login } = useAuth()
  const locationState = useLocation().state as LoginLocationState
  const [error, setError] = useState<string>()
  const isTenant = kind === "tenant"

  const { register, handleSubmit, formState } = useForm<LoginForm>({
    resolver: zodResolver(isTenant ? tenantSchema : platformSchema),
    defaultValues: {
      organisationId: isTenant ? (locationState?.organisationId ?? getLastOrganisationId()) : "",
      email: locationState?.email ?? "",
      password: "",
    },
  })
  const { errors, isSubmitting } = formState

  if (state.status === "checking") return <FullPageSpinner text="Checking your session" />
  // Also the way out after a successful login: the state changes and this line opens the first page
  if (state.status === "loggedIn") return <Navigate to={getStartPath(state.user, locationState?.wantedPath)} replace />

  async function submit(form: LoginForm) {
    setError(undefined)
    try {
      await login(kind, isTenant ? form.organisationId : null, { username: form.email, password: form.password })
    } catch (e) {
      setError(getLoginErrorMessage(e))
    }
  }

  const isExpired = state.status === "loggedOut" && state.reason === "expired"
  return (
    <AuthLayout
      title={isTenant ? "Provider login" : "Log in"}
      description={isTenant ? "For staff of an electricity provider" : "For customers and staff of the service company"}
    >
      <form noValidate className="space-y-4" onSubmit={(event) => void handleSubmit(submit)(event)}>
        {error && <Message type="error">{error}</Message>}
        {!error && isExpired && <Message type="info">Your session has ended. Please log in again.</Message>}
        {!error && !isExpired && locationState?.hasRegistered && <Message type="success">Your account is ready. Log in with your new password.</Message>}
        {isTenant && (
          <TextField
            label="Organisation ID" autoComplete="off" spellCheck={false} error={errors.organisationId?.message}
            hint="The “Tenant Id” from your invitation email. This browser remembers it." {...register("organisationId")}
          />
        )}
        <TextField label="Email" type="email" autoComplete="username" error={errors.email?.message} {...register("email")} />
        <PasswordField label="Password" autoComplete="current-password" error={errors.password?.message} {...register("password")} />
        <SubmitButton isSubmitting={isSubmitting} className="w-full">Log in</SubmitButton>
      </form>
      <div className="text-muted-foreground mt-6 space-y-2 border-t pt-5 text-sm">
        <p>
          {isTenant ? "Customer or staff of the service company?" : "Do you work for an electricity provider?"}{" "}
          <Link to={isTenant ? "/login" : "/tenant/login"} className="text-primary font-medium underline-offset-4 hover:underline">
            {isTenant ? "Go to the general login" : "Go to the provider login"}
          </Link>
        </p>
        <p>
          Have you received an invitation?{" "}
          <Link to={isTenant ? "/tenant/register" : "/register"} className="text-primary font-medium underline-offset-4 hover:underline">
            Create your account
          </Link>
        </p>
      </div>
    </AuthLayout>
  )
}
