import { render } from "@testing-library/react"
import { AxiosError, AxiosHeaders, type InternalAxiosRequestConfig } from "axios"
import { createElement } from "react"
import { api, type Params } from "@/api/client"
import { App } from "@/App"
import { PROVIDER_ROLES, type Role } from "@/auth/roles"
import { startSession, type LoginKind } from "@/auth/session"
import type { CurrentUserResponse } from "@/types/api"

// These tests do not use the real backend. They check only what the frontend does with its answers.

export type FakeRequest = { method: string; url: string; params: Params; body: unknown; token?: string; tenantId?: string }
type Answer = { status?: number; data?: unknown; message?: string; field?: string }
type Handler = Answer | ((request: FakeRequest) => Answer | Promise<Answer>)

/**
 * Answers the requests of the test: fakeBackend({ "POST /platform/auth/login": { data: tokens } })
 * Returns the list of all requests, so a test can check what was sent.
 */
export function fakeBackend(handlers: Record<string, Handler>) {
  const requests: FakeRequest[] = []
  api.defaults.adapter = async (config: InternalAxiosRequestConfig) => {
    const headers = AxiosHeaders.from(config.headers)
    const request: FakeRequest = {
      method: config.method!.toUpperCase(),
      url: config.url!,
      params: config.params ?? {},
      body: typeof config.data === "string" ? JSON.parse(config.data) : config.data,
      token: headers.get("Authorization")?.toString(),
      tenantId: headers.get("X-TENANT-NAME")?.toString(),
    }
    requests.push(request)
    const handler = handlers[`${request.method} ${request.url}`] ?? { status: 404, message: "Not found in this test" }
    const { status = 200, data = null, message, field } = typeof handler === "function" ? await handler(request) : handler
    const errorResponseList = message ? [{ message, field, statusCode: status, localDateTime: "" }] : []
    const response = { status, statusText: "", headers: {}, config, data: { data, errorResponseList } }
    if (status >= 400) throw new AxiosError("Request failed", undefined, config, null, response)
    return response
  }
  return requests
}

export const TENANT_A = "11111111-1111-1111-1111-111111111111"
export const TENANT_B = "22222222-2222-2222-2222-222222222222"
export const TOKENS = { accessToken: "access-1", refreshToken: "refresh-1" }

export function createUser(role: string, changes: Partial<CurrentUserResponse> = {}): CurrentUserResponse {
  return { id: 1, fullName: "Atharva Bhatkande", email: "atharvabhatkande@electrohub.com", role, enabled: true, tenantId: null, providerName: null, locations: [], ...changes } as CurrentUserResponse
}

/** Opens the whole application at an address, like a browser */
export function openApp(path: string) {
  window.history.replaceState(null, "", path)
  return render(createElement(App))
}

/** Like a reload of the page: the refresh token is stored, the access token is gone */
export function storeSession(kind: LoginKind, tenantId: string | null = null) {
  startSession({ kind, tenantId, refreshToken: TOKENS.refreshToken }, "")
}

export const EMPTY_PAGE = { data: [], page: 0, size: 1, totalElements: 0, totalPages: 0, last: true }

/** The list answer of the backend with all rows on one page */
export function pageOf<T>(...rows: T[]) {
  return { data: rows, page: 0, size: 100, totalElements: rows.length, totalPages: 1, last: true }
}

/** Stores a session and returns the two answers that every start with it needs */
export function loggedIn(role: string, changes: Partial<CurrentUserResponse> = {}): Record<string, Handler> {
  const kind = PROVIDER_ROLES.includes(role as Role) ? "tenant" : "platform"
  const tenantId = kind === "tenant" ? TENANT_A : null
  storeSession(kind, tenantId)
  return {
    [`POST /${kind}/auth/refresh`]: { data: { accessToken: TOKENS.accessToken } },
    [`GET /${kind}/me`]: { data: createUser(role, { ...(tenantId && { tenantId }), ...changes }) },
  }
}
