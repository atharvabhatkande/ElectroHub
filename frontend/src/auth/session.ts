// Keeps the login of this browser. Only this file knows where the tokens are stored.
//
// Access token:  only in memory. It is gone after a reload, and then the refresh token gets a new one.
// Refresh token: in localStorage, because the backend returns it as JSON and not as an HttpOnly cookie.
//                Risk: JavaScript that an attacker injects into this page could read it. An HttpOnly cookie would be safer.
//                So this project never inserts HTML from data (no dangerouslySetInnerHTML).

/** "platform": service company and customers. "tenant": staff of an electricity provider. */
export type LoginKind = "platform" | "tenant"

export type Session = {
  kind: LoginKind
  /** ID of the provider, only for kind "tenant" */
  tenantId: string | null
  refreshToken: string
}

export const SESSION_KEY = "esm.session"
const LAST_ORGANISATION_KEY = "esm.lastOrganisationId"

let session = readStoredSession()
let accessToken: string | null = null
// Goes up with every login and logout. A request remembers it, so a late answer can never be mixed with a new login.
let sessionNumber = 0

function readStoredSession(): Session | null {
  try {
    const stored = JSON.parse(localStorage.getItem(SESSION_KEY) ?? "null") as Session | null
    return stored?.refreshToken ? stored : null
  } catch {
    return null
  }
}

export function getSession() {
  return session
}

export function getSessionNumber() {
  return sessionNumber
}

export function getAccessToken() {
  return accessToken
}

export function setAccessToken(token: string) {
  accessToken = token
}

export function startSession(newSession: Session, newAccessToken: string) {
  session = newSession
  accessToken = newAccessToken
  sessionNumber++
  localStorage.setItem(SESSION_KEY, JSON.stringify(newSession))
}

export function endSession() {
  session = null
  accessToken = null
  sessionNumber++
  localStorage.removeItem(SESSION_KEY)
}

/** The organisation ID is long, so the login page fills in the last one. It is not a secret. */
export function getLastOrganisationId() {
  return localStorage.getItem(LAST_ORGANISATION_KEY) ?? ""
}

export function rememberOrganisationId(tenantId: string) {
  localStorage.setItem(LAST_ORGANISATION_KEY, tenantId)
}
