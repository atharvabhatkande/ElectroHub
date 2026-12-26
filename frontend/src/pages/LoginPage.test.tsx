import { screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import { createUser, fakeBackend, openApp, TENANT_A, TOKENS } from "@/test/fakeBackend"

async function fillAndSubmit(email = "atharvabhatkande@electrohub.com", password = "test-password") {
  await userEvent.type(screen.getByLabelText("Email"), email)
  await userEvent.type(screen.getByLabelText("Password"), password)
  await userEvent.click(screen.getByRole("button", { name: "Log in" }))
}

describe("platform login", () => {
  it("shows what is wrong and sends nothing", async () => {
    const requests = fakeBackend({})
    openApp("/login")
    await userEvent.type(screen.getByLabelText("Email"), "asha")
    await userEvent.click(screen.getByRole("button", { name: "Log in" }))
    expect(await screen.findByText("Enter a valid email address")).toBeVisible()
    expect(screen.getByText("Enter your password")).toBeVisible()
    expect(requests).toHaveLength(0)
  })

  it("shows and hides the password", async () => {
    fakeBackend({})
    openApp("/login")
    await userEvent.click(screen.getByRole("button", { name: "Show password" }))
    expect(screen.getByLabelText("Password")).toHaveAttribute("type", "text")
    await userEvent.click(screen.getByRole("button", { name: "Hide password" }))
    expect(screen.getByLabelText("Password")).toHaveAttribute("type", "password")
  })

  it("logs in, loads the user and opens the dashboard", async () => {
    const requests = fakeBackend({
      "POST /platform/auth/login": { data: TOKENS },
      "GET /platform/me": { data: createUser("TECHNICIAN") },
    })
    openApp("/login")
    await fillAndSubmit()
    expect(await screen.findByRole("heading", { name: "Welcome, Atharva Bhatkande" })).toBeVisible()
    expect(window.location.pathname).toBe("/dashboard")
    expect(requests[0].body).toEqual({ username: "atharvabhatkande@electrohub.com", password: "test-password" })
    expect(requests[0].tenantId).toBeUndefined()
    expect(requests[1].token).toBe("Bearer access-1")
    // The access token and the password must never reach the browser storage
    expect(JSON.stringify(localStorage)).not.toMatch(/access-1|test-password/)
  })

  it("disables the button while the request runs", async () => {
    let answer = () => {}
    fakeBackend({ "POST /platform/auth/login": () => new Promise((resolve) => (answer = () => resolve({ status: 401, message: "Bad Credentials" }))) })
    openApp("/login")
    await fillAndSubmit()
    expect(screen.getByRole("button", { name: "Log in" })).toBeDisabled()
    answer()
    await waitFor(() => expect(screen.getByRole("button", { name: "Log in" })).toBeEnabled())
  })

  it.each([
    [401, "Bad Credentials", /email or password is wrong, or the account is disabled/],
    [429, "Too many login attempts. Please try again later", /Too many login attempts/],
  ])("shows a message for status %i", async (status, message, expected) => {
    const requests = fakeBackend({ "POST /platform/auth/login": { status, message } })
    openApp("/login")
    await fillAndSubmit()
    expect(await screen.findByRole("alert")).toHaveTextContent(expected)
    expect(requests).toHaveLength(1) // no refresh and no second try
  })
})

describe("provider login", () => {
  it("needs a complete organisation ID", async () => {
    const requests = fakeBackend({})
    openApp("/tenant/login")
    await userEvent.type(screen.getByLabelText("Organisation ID"), "tata")
    await fillAndSubmit()
    expect(await screen.findByText(/Enter the complete organisation ID/)).toBeVisible()
    expect(requests).toHaveLength(0)
  })

  it("sends the organisation ID as header and shows the provider", async () => {
    const requests = fakeBackend({
      "POST /tenant/auth/login": { data: TOKENS },
      "GET /tenant/me": { data: createUser("PERSONNEL", { tenantId: TENANT_A, providerName: "Provider A" }) },
    })
    openApp("/tenant/login")
    await userEvent.type(screen.getByLabelText("Organisation ID"), TENANT_A)
    await fillAndSubmit()
    await screen.findByRole("heading", { name: "Welcome, Atharva Bhatkande" })
    expect(window.location.pathname).toBe("/provider/dashboard")
    expect(screen.getAllByText("Provider A").length).toBeGreaterThan(0)
    expect(requests[0].tenantId).toBe(TENANT_A)
    expect(requests[1].tenantId).toBeUndefined() // after the login the backend reads the provider from the token
  })

  it("explains an unknown organisation", async () => {
    fakeBackend({ "POST /tenant/auth/login": { status: 401, message: "Unauthorized" } })
    openApp("/tenant/login")
    await userEvent.type(screen.getByLabelText("Organisation ID"), TENANT_A)
    await fillAndSubmit()
    expect(await screen.findByRole("alert")).toHaveTextContent(/organisation ID is unknown/)
  })
})
