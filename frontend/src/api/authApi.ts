import { api, getData, tenantHeader } from "@/api/client"
import type { LoginKind } from "@/auth/session"
import type { ApiResponse, CurrentUserResponse, LoginRequest, LoginResponseTokens, RegisterRequest } from "@/types/api"

export async function login(kind: LoginKind, tenantId: string | null, request: LoginRequest) {
  const response = await api.post<ApiResponse<LoginResponseTokens>>(`/${kind}/auth/login`, request, {
    headers: tenantHeader(tenantId),
  })
  return response.data.data!
}

/** "poc" is the first contact person of a provider. Their invitation comes from the service company. */
export type RegistrationKind = "platform" | "staff" | "poc"

const REGISTRATION_URL: Record<RegistrationKind, string> = {
  platform: "/platform/auth/register",
  staff: "/tenant/auth/register",
  poc: "/tenant/auth/register/poc",
}

export async function register(kind: RegistrationKind, tenantId: string | null, request: RegisterRequest) {
  await api.post(REGISTRATION_URL[kind], request, { headers: tenantHeader(tenantId) })
}

export async function logout(kind: LoginKind) {
  await api.post(`/${kind}/auth/logout`, undefined, { timeout: 5000 })
}

export function getCurrentUser(kind: LoginKind) {
  return getData<CurrentUserResponse>(`/${kind}/me`)
}

export async function updateName(kind: LoginKind, fullName: string) {
  const response = await api.patch<ApiResponse<CurrentUserResponse>>(`/${kind}/me`, { fullName })
  return response.data.data!
}
