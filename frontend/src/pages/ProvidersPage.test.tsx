import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { expect, it } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf, TENANT_A, TENANT_B } from "@/test/fakeBackend"

const provider = (tenantId: string, providerName: string, active = true) => ({ tenantId, providerName, schemaName: "internal_schema", invitedBy: "s@electrohub.com", active })
const sales = (email: string, enabled = true) => ({ staffId: 1, fullName: null, email, role: "SALES", enabled })
const dialog = () => within(screen.getByRole("dialog"))

it("loads every page of the providers and filters them", async () => {
  fakeBackend({
    ...loggedIn("SALES"),
    "GET /platform/tenant/page/0": { data: { ...pageOf(provider(TENANT_A, "Alpha Power")), last: false } },
    "GET /platform/tenant/page/1": { data: pageOf(provider(TENANT_B, "Beta Power", false)) },
  })
  openApp("/providers")
  expect(await screen.findByRole("cell", { name: "Alpha Power" })).toBeVisible()
  expect(screen.getByRole("cell", { name: "Beta Power" })).toBeVisible()
  expect(screen.queryByText("internal_schema")).not.toBeInTheDocument()
  await userEvent.selectOptions(screen.getByLabelText("Status"), "false")
  expect(screen.queryByRole("cell", { name: "Alpha Power" })).not.toBeInTheDocument()
  await userEvent.type(screen.getByLabelText("Search provider"), "alpha")
  expect(await screen.findByText("No providers")).toBeVisible()
})

it("adds a provider once, with a valid name", async () => {
  const providers: object[] = []
  let finish = () => {}
  const requests = fakeBackend({
    ...loggedIn("SALES"),
    "GET /platform/tenant/page/0": () => ({ data: pageOf(...providers) }),
    "POST /platform/tenant/onboard": async () => {
      await new Promise<void>((resolve) => (finish = resolve))
      providers.push(provider(TENANT_A, "Alpha Power"))
      return { data: { message: "ok" } }
    },
  })
  openApp("/providers")
  await userEvent.click(await screen.findByRole("button", { name: "Add provider" }))
  await userEvent.type(dialog().getByLabelText("Name of the provider"), "4 Power!")
  await userEvent.type(dialog().getByLabelText("Email of the contact person"), "poc@electrohub.com{Enter}")
  expect(await dialog().findByText(/Start with a letter/)).toBeVisible()
  await userEvent.clear(dialog().getByLabelText("Name of the provider"))
  await userEvent.type(dialog().getByLabelText("Name of the provider"), "Alpha Power")
  const button = dialog().getByRole("button", { name: "Add provider" })
  await userEvent.click(button)
  await waitFor(() => expect(button).toBeDisabled())
  await userEvent.click(button)
  finish()
  expect(await screen.findByRole("cell", { name: "Alpha Power" })).toBeVisible()
  expect(requests.filter(({ url }) => url === "/platform/tenant/onboard")).toHaveLength(1)
})

it("deactivates a provider only after a confirmation", async () => {
  const requests = fakeBackend({
    ...loggedIn("MANAGEMENT"),
    "GET /platform/tenant/page/0": { data: pageOf(provider(TENANT_A, "Alpha Power")) },
    [`PATCH /platform/tenant/${TENANT_A}`]: { data: {} },
  })
  openApp("/providers")
  await userEvent.click(await screen.findByRole("button", { name: "Deactivate Alpha Power" }))
  await userEvent.click(within(screen.getByRole("alertdialog")).getByRole("button", { name: "Deactivate" }))
  await waitFor(() => expect(requests.find(({ method }) => method === "PATCH")?.body).toEqual({ isActive: false }))
})

const portfolio = { portfolioId: 7, tenantResponse: provider(TENANT_A, "Alpha Power"), salesPersonEmail: "old@electrohub.com", active: true }

it("management can deactivate a portfolio of a disabled sales person", async () => {
  const requests = fakeBackend({
    ...loggedIn("MANAGEMENT"),
    "GET /platform/portfolio": { data: pageOf(portfolio) },
    "GET /platform/tenant/page/0": { data: pageOf(provider(TENANT_A, "Alpha Power")) },
    "GET /platform/staff": { data: pageOf(sales("old@electrohub.com", false), sales("new@electrohub.com")) },
    "PATCH /platform/portfolio/7": { data: { message: "ok" } },
  })
  openApp("/portfolios")
  await userEvent.click(await screen.findByRole("button", { name: /^Change Alpha Power/ }))
  expect(await dialog().findByLabelText("Sales person")).toHaveValue("old@electrohub.com")
  await userEvent.selectOptions(dialog().getByLabelText("Status"), "inactive")
  await userEvent.click(dialog().getByRole("button", { name: "Save" }))
  await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument())
  expect(requests.find(({ method }) => method === "PATCH")?.body).toEqual({ tenantId: TENANT_A, isActive: false })
})

it("sales can read portfolios but not change them", async () => {
  fakeBackend({ ...loggedIn("SALES"), "GET /platform/portfolio": { data: pageOf(portfolio) } })
  openApp("/portfolios")
  expect(await screen.findByRole("cell", { name: "Alpha Power" })).toBeVisible()
  expect(screen.queryByRole("button", { name: /^Change|^Assign/ })).not.toBeInTheDocument()
})
