import { screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { expect, it } from "vitest"
import { fakeBackend, openApp, TENANT_A } from "@/test/fakeBackend"

async function fill(repeatedPassword = "test-password") {
  await userEvent.type(screen.getByLabelText("Email"), "atharvabhatkande@electrohub.com")
  await userEvent.type(screen.getByLabelText("Invitation code"), "code-1")
  await userEvent.type(screen.getByLabelText("Full name"), "Atharva Bhatkande")
  await userEvent.type(screen.getByLabelText("Password"), "test-password")
  await userEvent.type(screen.getByLabelText("Repeat password"), repeatedPassword)
}
const submit = () => userEvent.click(screen.getByRole("button", { name: "Create account" }))

it("needs all fields and equal passwords", async () => {
  const requests = fakeBackend({})
  openApp("/register")
  await submit()
  expect(await screen.findByText("Enter the code from your invitation email")).toBeVisible()
  expect(screen.getByText(/Use 2 to 100 letters/)).toBeVisible()
  await fill("something-else")
  await submit()
  expect(await screen.findByText("The passwords are not the same")).toBeVisible()
  expect(requests).toHaveLength(0)
})

it("registers on the platform and continues with the login", async () => {
  const requests = fakeBackend({ "POST /platform/auth/register": {} })
  openApp("/register")
  await fill()
  await submit()
  expect(await screen.findByText(/Your account is ready/)).toBeVisible()
  expect(window.location.pathname).toBe("/login")
  expect(screen.getByLabelText("Email")).toHaveValue("atharvabhatkande@electrohub.com")
  expect(requests[0].body).toEqual({ username: "atharvabhatkande@electrohub.com", code: "code-1", fullName: "Atharva Bhatkande", password: "test-password" })
})

it.each([
  ["/tenant/register", "/tenant/auth/register"],
  ["/tenant/register/poc", "/tenant/auth/register/poc"],
])("%s sends the organisation ID and continues with the provider login", async (page, url) => {
  const requests = fakeBackend({ [`POST ${url}`]: {} })
  openApp(page)
  await userEvent.type(screen.getByLabelText("Organisation ID"), TENANT_A)
  await fill()
  await submit()
  expect(await screen.findByText(/Your account is ready/)).toBeVisible()
  expect(window.location.pathname).toBe("/tenant/login")
  expect(screen.getByLabelText("Organisation ID")).toHaveValue(TENANT_A)
  expect(requests[0].tenantId).toBe(TENANT_A)
})

it.each([
  [401, "Please Verify your email", /This invitation is not valid/],
  [409, "User Already Exist", /already an account/],
])("explains status %i", async (status, message, expected) => {
  fakeBackend({ "POST /platform/auth/register": { status, message } })
  openApp("/register")
  await fill()
  await submit()
  expect(await screen.findByRole("alert")).toHaveTextContent(expected)
  expect(window.location.pathname).toBe("/register")
})

it("shows a message of the backend below the field", async () => {
  fakeBackend({ "POST /platform/auth/register": { status: 400, message: "Password is too weak", field: "password" } })
  openApp("/register")
  await fill()
  await submit()
  expect(await screen.findByText("Password is too weak")).toBeVisible()
  expect(screen.getByLabelText("Password")).toBeInvalid()
})
