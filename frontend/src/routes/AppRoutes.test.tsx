import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import { getSession } from "@/auth/session"
import { NAVIGATION } from "@/routes/navigation"
import { createUser, EMPTY_PAGE, fakeBackend, loggedIn, openApp, storeSession, TENANT_A, TENANT_B, TOKENS } from "@/test/fakeBackend"

function platformSession(role: string) {
  storeSession("platform")
  return { "POST /platform/auth/refresh": { data: { accessToken: TOKENS.accessToken } }, "GET /platform/me": { data: createUser(role) } }
}
const menu = () => within(screen.getByRole("navigation", { name: "Main menu" }))
const menuLabels = () => menu().getAllByRole("link").map((link) => link.getAttribute("aria-label"))

describe("access", () => {
  it.each([["/customers", "/login"], ["/", "/login"], ["/provider/staff", "/tenant/login"]])("%s without login opens %s", async (path, login) => {
    fakeBackend({})
    openApp(path)
    await waitFor(() => expect(window.location.pathname).toBe(login))
  })

  it("opens the wanted page after the login", async () => {
    fakeBackend({ "POST /platform/auth/login": { data: TOKENS }, "GET /platform/me": { data: createUser("CRM_AGENT") } })
    openApp("/customers")
    await userEvent.type(await screen.findByLabelText("Email"), "atharvabhatkande@electrohub.com")
    await userEvent.type(screen.getByLabelText("Password"), "test-password{Enter}")
    expect(await screen.findByRole("heading", { name: "Customers" })).toBeVisible()
  })

  it.each([
    ["TECHNICIAN", "/staff"],
    ["CUSTOMER", "/customers"],
    ["SALES", "/invoices"],
    ["SUPER_ADMIN", "/provider/customers"],
    ["SALES", "/staff"],
    ["SALES", "/locations"],
    ["STATE_HEAD", "/providers"],
    ["CITY_HEAD", "/portfolios"],
    ["MANAGEMENT", "/provider/staff"],
    ["MANAGER", "/provider/meter-types"],
    ["PERSONNEL", "/provider/call-centres"],
    ["CRM_AGENT", "/installations"],
    ["TECHNICIAN", "/customers"],
    ["TECHNICIAN", "/meters"],
    ["CUSTOMER", "/bills"],
    ["BILLER", "/my-complaints"],
    ["CITY_HEAD", "/customer/complaints"],
    ["BILLER", "/provider/bills"],
    ["POC", "/customer/bills"],
  ])("%s cannot open %s", async (role, path) => {
    const requests = fakeBackend(platformSession(role))
    openApp(path)
    expect(await screen.findByRole("heading", { name: "Access denied" })).toBeVisible()
    expect(requests).toHaveLength(2) // only refresh and /me, no data of the page
  })

  it("shows a page for an unknown address", () => {
    fakeBackend({})
    openApp("/something")
    expect(screen.getByRole("heading", { name: "Page not found" })).toBeVisible()
  })

  it("ends an old session and asks for a new login", async () => {
    storeSession("tenant", TENANT_A)
    fakeBackend({ "POST /tenant/auth/refresh": { status: 401, message: "Session Expired ! Please Login Again" } })
    openApp("/provider/customers")
    expect(await screen.findByText(/Your session has ended/)).toBeVisible()
    expect(window.location.pathname).toBe("/tenant/login")
    expect(getSession()).toBeNull()
  })

  it("keeps the session if the backend does not answer", async () => {
    storeSession("platform")
    fakeBackend({ "POST /platform/auth/refresh": { status: 503, message: "Not available" } })
    openApp("/dashboard")
    expect(await screen.findByRole("heading", { name: "The server cannot be reached" })).toBeVisible()
    expect(getSession()).not.toBeNull()
  })
})

describe("navigation", () => {
  it.each([
    ["SALES", ["Dashboard", "Providers", "Portfolios", "Customers", "Invitations"]],
    ["BILLER", ["Dashboard", "Meters and readings", "Bills"]],
    ["CUSTOMER", ["Dashboard", "My meters", "My bills", "My complaints"]],
  ])("shows %s only the own pages", async (role, labels) => {
    fakeBackend(platformSession(role))
    openApp("/dashboard")
    await screen.findByRole("heading", { name: "Welcome, Atharva Bhatkande" })
    expect(menuLabels()).toEqual(labels)
  })

  it("opens a page from the menu", async () => {
    fakeBackend(platformSession("BILLER"))
    openApp("/dashboard")
    await screen.findByRole("heading", { name: "Welcome, Atharva Bhatkande" })
    await userEvent.click(menu().getByRole("link", { name: "Bills" }))
    expect(await screen.findByRole("heading", { name: "Bills" })).toBeVisible()
  })
})

it.each(NAVIGATION.map(({ path, roles }) => [path, roles[0]]))("%s is a finished page for %s", async (path, role) => {
  fakeBackend({ ...loggedIn(role) })
  openApp(path)
  expect(await screen.findByRole("heading", { level: 1 })).toBeVisible()
})

describe("logout", () => {
  async function logOut() {
    await userEvent.click(screen.getByRole("button", { name: "User menu" }))
    await userEvent.click(await screen.findByRole("menuitem", { name: "Log out" }))
  }

  it.each([200, 500])("ends the session, also if the backend answers %i", async (status) => {
    const requests = fakeBackend({ ...platformSession("BILLER"), "POST /platform/auth/logout": { status } })
    openApp("/dashboard")
    await screen.findByRole("heading", { name: "Welcome, Atharva Bhatkande" })
    await logOut()
    await waitFor(() => expect(window.location.pathname).toBe("/login"))
    await waitFor(() => expect(document.title).toMatch(/^Log in/))
    expect(getSession()).toBeNull()
    expect(JSON.stringify(localStorage)).not.toContain(TOKENS.refreshToken)
    expect(requests.at(-1)).toMatchObject({ url: "/platform/auth/logout", token: "Bearer access-1" })
  })

  it("never shows numbers of one provider to the next one", async () => {
    storeSession("tenant", TENANT_A)
    let tenantId = TENANT_A
    fakeBackend({
      "POST /tenant/auth/refresh": { data: { accessToken: TOKENS.accessToken } },
      "POST /tenant/auth/login": { data: TOKENS },
      "POST /tenant/auth/logout": {},
      // Both users have the ID 1, because every provider has its own tables
      "GET /tenant/me": () => ({ data: createUser("PERSONNEL", { tenantId, providerName: tenantId === TENANT_A ? "Provider A" : "Provider B" }) }),
      "GET /tenant/complaint": { data: EMPTY_PAGE },
      "GET /tenant/customer": () =>
        tenantId === TENANT_A ? { data: { ...EMPTY_PAGE, totalElements: 4711 } } : new Promise(() => {}), // B never answers
    })
    openApp("/provider/dashboard")
    expect(await screen.findByText("4711")).toBeVisible()
    await logOut()
    tenantId = TENANT_B
    const organisation = await screen.findByLabelText("Organisation ID")
    await userEvent.clear(organisation)
    await userEvent.type(organisation, TENANT_B)
    await userEvent.type(screen.getByLabelText("Email"), "atharvabhatkande@electrohub.com")
    await userEvent.type(screen.getByLabelText("Password"), "test-password{Enter}")
    expect((await screen.findAllByText("Provider B")).length).toBeGreaterThan(0)
    expect(screen.queryByText("4711")).not.toBeInTheDocument()
  })
})
