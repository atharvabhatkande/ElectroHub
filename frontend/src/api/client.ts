import axios, { type InternalAxiosRequestConfig } from "axios"
import { ApiError, toApiError } from "@/api/apiError"
import { endSession, getAccessToken, getSession, getSessionNumber, setAccessToken } from "@/auth/session"
import type { AccessTokenResponse, ApiResponse } from "@/types/api"

/** Parameters after the ? in the address. Entries with undefined are left out. */
export type Params = Record<string, string | number | boolean | undefined>

type ApiRequest = InternalAxiosRequestConfig & { sessionNumber?: number; wasRetried?: boolean }

/**
 * All requests to the backend go through this object.
 * allowAbsoluteUrls: false means that a request can only go to the backend, so the token never reaches another website.
 */
export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? "http://localhost:8080/electrohub/v1",
  allowAbsoluteUrls: false,
  timeout: 30_000,
})

// These requests work without a login. An expired token would make the backend refuse them.
function isPublicUrl(url = "") {
  return /^\/(platform|tenant)\/auth\/(login|register|refresh)/.test(url)
}

/** Provider staff have no token before the login, so these requests name the provider in a header. */
export function tenantHeader(tenantId: string | null) {
  return tenantId ? { "X-TENANT-NAME": tenantId } : {}
}

// The AuthProvider sets this function, so the user interface learns that the session is over
let onSessionExpired = () => {}
export function setSessionExpiredHandler(handler: () => void) {
  onSessionExpired = handler
}

// Before every request: add the token
api.interceptors.request.use((config: ApiRequest) => {
  config.sessionNumber = getSessionNumber()
  const token = getAccessToken()
  if (token && !isPublicUrl(config.url)) config.headers.Authorization = `Bearer ${token}`
  return config
})

// After every request: a 401 usually means that the access token is older than 15 minutes. Get a new one and try once more.
api.interceptors.response.use(undefined, async (error: unknown) => {
  if (axios.isCancel(error)) throw error
  const request = axios.isAxiosError(error) ? (error.config as ApiRequest | undefined) : undefined
  const isExpired = axios.isAxiosError(error) && error.response?.status === 401
  if (!isExpired || !request || request.wasRetried || isPublicUrl(request.url) || !getSession()) {
    throw toApiError(error)
  }
  // Somebody logged out or in while this request was running. It must not run again with the token of the new user.
  if (request.sessionNumber !== getSessionNumber()) throw toApiError(error)

  await refreshAccessToken()
  if (request.sessionNumber !== getSessionNumber()) throw toApiError(error)
  request.wasRetried = true
  return api(request)
})

// If five requests fail together, all of them wait for the same refresh
let runningRefresh: Promise<void> | null = null

export function refreshAccessToken() {
  runningRefresh ??= requestAccessToken().finally(() => {
    runningRefresh = null
  })
  return runningRefresh
}

async function requestAccessToken() {
  const session = getSession()
  const startedIn = getSessionNumber()
  if (!session) throw new ApiError(401, "Please log in.")
  try {
    const response = await api.post<ApiResponse<AccessTokenResponse>>(
      `/${session.kind}/auth/refresh`,
      { refreshToken: session.refreshToken },
      { headers: tenantHeader(session.tenantId) },
    )
    if (startedIn === getSessionNumber()) setAccessToken(response.data.data!.accessToken)
  } catch (error) {
    // Only a clear "no" ends the session. If the server is just not reachable, the user stays logged in.
    const isRefused = error instanceof ApiError && (error.status === 401 || error.status === 400)
    if (isRefused && startedIn === getSessionNumber()) {
      endSession()
      onSessionExpired()
    }
    throw error
  }
}

/**
 * GET request that returns the content of "data" directly.
 * A few lists expect the page number in the address. Write "{page}" there: /platform/tenant/page/{page}
 */
export async function getData<T>(url: string, params: Params = {}, signal?: AbortSignal): Promise<T> {
  const response = await api.get<ApiResponse<T>>(url.replace("{page}", String(params.page ?? 0)), { params, signal })
  return response.data.data as T
}

/** GET request for a file, for example a photo. The token is in the header as always, so it never appears in an address. */
export async function getFile(url: string, params: Params = {}, signal?: AbortSignal): Promise<Blob> {
  const response = await api.get<Blob>(url, { params, signal, responseType: "blob" })
  return response.data
}

/** POST, PATCH or PUT with a JSON body. With FormData as body, Axios sends multipart instead. */
export async function sendData<T>(method: "post" | "patch" | "put", url: string, body: object): Promise<T> {
  const response = await api[method]<ApiResponse<T>>(url, body)
  return response.data.data as T
}
