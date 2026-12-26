import { useQueryClient } from "@tanstack/react-query"
import { createContext, useContext, useEffect, useState, type ReactNode } from "react"
import * as authApi from "@/api/authApi"
import { refreshAccessToken, setSessionExpiredHandler } from "@/api/client"
import type { CurrentUser, Role } from "@/auth/roles"
import { endSession, getSession, getSessionNumber, rememberOrganisationId, SESSION_KEY, startSession, type LoginKind } from "@/auth/session"
import type { CurrentUserResponse, LoginRequest } from "@/types/api"

/**
 * checking:    the page was opened and we ask the backend whether the stored session still works
 * unreachable: the backend did not answer, so we do not know
 */
type AuthState =
  | { status: "checking" }
  | { status: "unreachable" }
  | { status: "loggedOut"; reason: "notLoggedIn" | "expired" | "logout" }
  | { status: "loggedIn"; user: CurrentUser }

type Auth = {
  state: AuthState
  login: (kind: LoginKind, tenantId: string | null, request: LoginRequest) => Promise<void>
  logout: () => Promise<void>
  changeName: (fullName: string) => Promise<void>
  checkSession: () => Promise<void>
}

const AuthContext = createContext<Auth | null>(null)

function toCurrentUser(response: CurrentUserResponse, kind: LoginKind): CurrentUser {
  return { ...response, role: response.role as Role, kind }
}

/** Knows who is logged in. It surrounds the whole application, so every component can ask with useAuth(). */
export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [state, setState] = useState<AuthState>(() =>
    getSession() ? { status: "checking" } : { status: "loggedOut", reason: "notLoggedIn" },
  )

  // Runs once when the application starts
  useEffect(() => {
    setSessionExpiredHandler(() => {
      queryClient.clear()
      setState({ status: "loggedOut", reason: "expired" })
    })
    // Another browser tab logged in or out. Start again, so this tab never shows data of the previous user.
    const onStorage = (event: StorageEvent) => {
      if (event.key === SESSION_KEY || event.key === null) window.location.reload()
    }
    window.addEventListener("storage", onStorage)
    void restoreSession(setState)
    return () => window.removeEventListener("storage", onStorage)
  }, [queryClient])

  async function login(kind: LoginKind, tenantId: string | null, request: LoginRequest) {
    const tokens = await authApi.login(kind, tenantId, request)
    queryClient.clear()
    startSession({ kind, tenantId, refreshToken: tokens.refreshToken }, tokens.accessToken)
    try {
      const user = toCurrentUser(await authApi.getCurrentUser(kind), kind)
      if (tenantId) rememberOrganisationId(tenantId)
      setState({ status: "loggedIn", user })
    } catch (error) {
      endSession()
      throw error
    }
  }

  async function logout() {
    const session = getSession()
    try {
      // The backend deletes the refresh token, so it is useless from now on
      if (session) await authApi.logout(session.kind)
    } catch {
      // Without a connection we still log out in this browser
    }
    endSession()
    queryClient.clear()
    setState({ status: "loggedOut", reason: "logout" })
  }

  async function changeName(fullName: string) {
    if (state.status !== "loggedIn") return
    const kind = state.user.kind
    setState({ status: "loggedIn", user: toCurrentUser(await authApi.updateName(kind, fullName), kind) })
  }

  async function checkSession() {
    setState({ status: "checking" })
    await restoreSession(setState)
  }

  return <AuthContext value={{ state, login, logout, changeName, checkSession }}>{children}</AuthContext>
}

async function restoreSession(setState: (state: AuthState) => void) {
  const session = getSession()
  if (!session) return
  const startedIn = getSessionNumber()
  try {
    await refreshAccessToken()
    const user = toCurrentUser(await authApi.getCurrentUser(session.kind), session.kind)
    if (startedIn === getSessionNumber()) setState({ status: "loggedIn", user })
  } catch {
    // If the backend refused the token, the session is already over and the handler above has changed the state
    if (startedIn === getSessionNumber()) setState({ status: "unreachable" })
  }
}

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error("useAuth needs an AuthProvider around the component")
  return auth
}

/** For pages behind the login, where a user always exists */
export function useCurrentUser() {
  const { state } = useAuth()
  if (state.status !== "loggedIn") throw new Error("useCurrentUser works only behind ProtectedRoute")
  return state.user
}
