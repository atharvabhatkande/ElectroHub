import { describe, expect, it, vi } from "vitest"
import { api, getData, setSessionExpiredHandler } from "@/api/client"
import { ApiError } from "@/api/apiError"
import { endSession, getAccessToken, getSession, startSession } from "@/auth/session"
import { fakeBackend, TENANT_A, type FakeRequest } from "@/test/fakeBackend"

const isNew = (request: FakeRequest) => request.token === "Bearer new"
const expired = { status: 401, message: "Session Expired" }
const login = () => startSession({ kind: "tenant", tenantId: TENANT_A, refreshToken: "refresh-1" }, "old")

describe("token refresh", () => {
  it("gets one new token for several requests and repeats them", async () => {
    login()
    const requests = fakeBackend({
      "POST /tenant/auth/refresh": { data: { accessToken: "new" } },
      "GET /tenant/customer": (request) => (isNew(request) ? { data: "customers" } : expired),
      "PATCH /tenant/me": (request) => (isNew(request) ? { data: request.body } : expired),
    })
    const [customers, , patched] = await Promise.all([
      getData("/tenant/customer"), getData("/tenant/customer"), api.patch("/tenant/me", { fullName: "Atharva" }),
    ])
    expect(customers).toBe("customers")
    expect(patched.data.data).toEqual({ fullName: "Atharva" })
    const refreshes = requests.filter((request) => request.url.endsWith("/refresh"))
    expect(refreshes).toHaveLength(1)
    // The old token must not be sent here, otherwise the backend refuses the request
    expect(refreshes[0]).toMatchObject({ body: { refreshToken: "refresh-1" }, tenantId: TENANT_A, token: undefined })
  })

  it("repeats a request only once", async () => {
    login()
    const requests = fakeBackend({ "POST /tenant/auth/refresh": { data: { accessToken: "new" } }, "GET /tenant/customer": expired })
    await expect(getData("/tenant/customer")).rejects.toMatchObject({ status: 401 })
    expect(requests).toHaveLength(3)
  })

  it("logs out if the refresh is refused", async () => {
    login()
    const onExpired = vi.fn()
    setSessionExpiredHandler(onExpired)
    const requests = fakeBackend({ "POST /tenant/auth/refresh": expired, "GET /tenant/customer": expired })
    await expect(getData("/tenant/customer")).rejects.toBeInstanceOf(ApiError)
    expect(onExpired).toHaveBeenCalledOnce()
    expect(getSession()).toBeNull()
    expect(requests).toHaveLength(2)
  })

  it("does not give the token of the old session to a new login", async () => {
    login()
    const requests = fakeBackend({
      "GET /tenant/customer": expired,
      "POST /tenant/auth/refresh": () => {
        endSession()
        startSession({ kind: "platform", tenantId: null, refreshToken: "refresh-2" }, "other-user")
        return { data: { accessToken: "new" } }
      },
    })
    await expect(getData("/tenant/customer")).rejects.toMatchObject({ status: 401 })
    expect(getAccessToken()).toBe("other-user")
    expect(requests).toHaveLength(2) // the old request did not run again
  })
})

it("does not refresh for a missing right", async () => {
  login()
  const requests = fakeBackend({ "GET /tenant/staff": { status: 403, message: "Forbidden" } })
  await expect(getData("/tenant/staff")).rejects.toMatchObject({ status: 403, message: "Forbidden" })
  expect(requests).toHaveLength(1)
})

it("sends requests only to the backend", () => {
  expect(api.getUri({ url: "https://example.com/steal" })).toMatch(/^http:\/\/localhost:8080\/electrohub\/v1\//)
})

it("does not put the request with the token into an error", async () => {
  login()
  fakeBackend({ "GET /tenant/staff": { status: 500, message: "Failed" } })
  const error: unknown = await getData("/tenant/staff").catch((e: unknown) => e)
  expect(JSON.stringify(error) + String(error)).not.toMatch(/old|refresh-1/)
})
