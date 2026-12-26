import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { expect, it } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf, TENANT_A, TENANT_B } from "@/test/fakeBackend"

const provider = (tenantId: string, providerName: string) => ({ tenantId, providerName, schemaName: "internal", invitedBy: null, active: true })
const bill = (tenantBillingId: number, amount: number, billingStatus = "PENDING") => ({
  tenantBillingId, amount, billingStatus, billingDate: "2026-12-01T10:00:00", dueDate: "2027-01-15T00:00:00",
})
const providers = { "GET /platform/tenant/page/0": { data: pageOf(provider(TENANT_A, "Alpha Power"), provider(TENANT_B, "Beta Power")) } }
const dialog = () => within(screen.getByRole("dialog"))
const firstCells = () => screen.getAllByRole("row").slice(1).map((row) => within(row).getAllByRole("cell")[0].textContent)

it("shows grouped invoices in the wanted order and filters by provider", async () => {
  const requests = fakeBackend({
    ...loggedIn("MANAGEMENT"), ...providers,
    "GET /platform/tenant-billing/page/0": {
      data: pageOf(
        { tenantId: TENANT_A, providerName: "Alpha Power", bills: [bill(3, 1290.5), bill(1, 50)] },
        { tenantId: TENANT_B, providerName: "Beta Power", bills: [bill(2, 700)] },
      ),
    },
    [`GET /platform/tenant-billing/tenant/${TENANT_B}/page/0`]: { data: pageOf({ ...bill(2, 700), tenant: provider(TENANT_B, "Beta Power") }) },
  })
  openApp("/invoices")
  expect(await screen.findByText("₹1,290.50")).toBeVisible()
  expect(firstCells()).toEqual(["3", "2", "1"])
  await userEvent.selectOptions(screen.getByLabelText("Provider"), "Beta Power")
  await waitFor(() => expect(firstCells()).toEqual(["2"]))
  expect(requests.at(-1)?.url).toContain(TENANT_B)
})

it("checks the amount and the date before it creates an invoice", async () => {
  const requests = fakeBackend({
    ...loggedIn("MANAGEMENT"), ...providers,
    "GET /platform/tenant-billing/page/0": { data: pageOf() },
    "POST /platform/tenant-billing": { data: { message: "ok" } },
  })
  openApp("/invoices")
  await userEvent.click(await screen.findByRole("button", { name: "Create invoice" }))
  await dialog().findByRole("option", { name: "Alpha Power" })
  await userEvent.selectOptions(dialog().getByLabelText("Provider"), "Alpha Power")
  await userEvent.type(dialog().getByLabelText("Amount in rupees"), "10.555")
  await userEvent.type(dialog().getByLabelText("Due date"), "2020-01-01")
  await userEvent.click(dialog().getByRole("button", { name: "Create invoice" }))
  expect(await dialog().findByText(/Enter an amount/)).toBeVisible()
  expect(dialog().getByText("Must be after today")).toBeVisible()

  await userEvent.clear(dialog().getByLabelText("Amount in rupees"))
  await userEvent.type(dialog().getByLabelText("Amount in rupees"), "1500.50")
  await userEvent.clear(dialog().getByLabelText("Due date"))
  await userEvent.type(dialog().getByLabelText("Due date"), "2099-01-31")
  await userEvent.click(dialog().getByRole("button", { name: "Create invoice" }))
  await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument())
  expect(requests.find(({ method, url }) => method === "POST" && url === "/platform/tenant-billing")?.body)
    .toEqual({ tenantId: TENANT_A, amount: 1500.5, dueDate: "2099-01-31T00:00:00" })
})

it("changes the status of an invoice", async () => {
  let status = "PENDING"
  fakeBackend({
    ...loggedIn("MANAGEMENT"), ...providers,
    "GET /platform/tenant-billing/page/0": () => ({ data: pageOf({ tenantId: TENANT_A, providerName: "Alpha Power", bills: [bill(3, 100, status)] }) }),
    "PATCH /platform/tenant-billing/status/3": ({ body }) => {
      status = (body as { billingStatus: string }).billingStatus
      return { data: { message: "ok" } }
    },
  })
  openApp("/invoices")
  await userEvent.click(await screen.findByRole("button", { name: "Change status of invoice 3" }))
  await userEvent.selectOptions(dialog().getByLabelText("Status"), "PAID")
  await userEvent.click(dialog().getByRole("button", { name: "Save status" }))
  expect(await screen.findByRole("cell", { name: "Paid" })).toBeVisible()
})
