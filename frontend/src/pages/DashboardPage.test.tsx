import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf, TENANT_A, TENANT_B, type FakeRequest } from "@/test/fakeBackend"
import { getLastMonths } from "@/lib/format"

const area = { type: "AREA" as const, id: 1, name: "Altinho" }
const total = (totalElements: number) => ({ data: { data: [], page: 0, size: 1, totalElements, totalPages: totalElements, last: false } })
const rows = (name: string) => within(screen.getByRole("list", { name })).getAllByRole("listitem").map((row) => row.textContent)
const providers = { "GET /platform/providers": { data: pageOf({ tenantId: TENANT_A, providerName: "Alpha" }, { tenantId: TENANT_B, providerName: "Beta" }) } }

const bill = (billId: number, billingMonth: string, unitsConsumed: number, totalAmount: number) => ({
  billId, billingMonth, unitsConsumed, totalAmount, meterNumber: "E9B105CEF7", dueDate: "2027-01-26T10:00:00", generatedAt: "2026-12-26T10:00:00", billStatus: "PENDING",
})

describe("customer", () => {
  const customer = () => ({
    ...loggedIn("CUSTOMER"), ...providers, "GET /platform/customer/meters": total(1),
    "GET /platform/customer/complaints": ({ params }: FakeRequest) => (params.tenantId === TENANT_B ? total(0) : total(params.status ? 2 : 5)),
    "GET /platform/customer/bills": ({ params }: FakeRequest) =>
      params.tenantId === TENANT_B ? total(0) : { data: { ...pageOf(bill(8, "2026-12", 123, 1290.95), bill(7, "2026-11", 1200, 12000.5)), totalElements: 14 } },
  })

  it("shows the latest bill, the history of its meter and open complaints", async () => {
    const requests = fakeBackend(customer())
    openApp("/dashboard")
    expect(await screen.findByText("₹1,290.95")).toBeVisible()
    await screen.findByRole("list", { name: "Used electricity" })
    expect(rows("Used electricity")).toEqual(["1,200Nov 26", "123Dec 26"]) // the oldest first
    expect(rows("Bill amounts")).toEqual(["12,001Nov 26", "1,291Dec 26"])
    const numbers = within(screen.getByRole("region", { name: "Numbers" }))
    expect(numbers.getByText("14")).toBeVisible() // the total of the backend, not the 2 loaded rows
    expect(numbers.getByText("3")).toBeVisible() // 5 complaints without the 2 resolved ones
    expect(requests.find(({ params }) => params.meterNo)?.params).toMatchObject({ meterNo: "E9B105CEF7", size: 6 })
  })

  it("shows nothing of the first provider after changing to another one", async () => {
    fakeBackend(customer())
    openApp("/dashboard")
    await screen.findByText("₹1,290.95")
    await userEvent.selectOptions(screen.getByLabelText("Provider"), "Beta")
    expect(await screen.findByText("Your first bill is created after the first monthly reading.")).toBeVisible()
    expect(screen.queryByText("₹1,290.95")).not.toBeInTheDocument()
    expect(screen.queryByRole("list", { name: "Used electricity" })).not.toBeInTheDocument()
  })
})

describe("provider", () => {
  const complaints = ({ params }: FakeRequest) => (params.status === "PENDING" ? total(4) : params.status ? total(0) : { data: pageOf() })

  it("shows complaints by status, and a bar opens the list with this filter", async () => {
    const requests = fakeBackend({ ...loggedIn("POC"), "GET /tenant/complaint": complaints, "GET /tenant/bill": ({ params }) => total(params.month === getLastMonths(1)[0] ? 7 : 0) })
    openApp("/provider/dashboard")
    await screen.findByRole("list", { name: "Complaints by status" })
    expect(rows("Complaints by status")).toEqual(["Pending4", "Assigned0", "In progress0", "Fixed0", "Escalated0", "Resolved0"])
    await screen.findByRole("list", { name: "Bills by month" })
    expect(rows("Bills by month")).toHaveLength(6)
    expect(rows("Bills by month").at(-1)).toMatch(/^7/)
    await userEvent.click(screen.getByRole("link", { name: "Pending4" }))
    expect(await screen.findByLabelText("Status")).toHaveValue("PENDING")
    await waitFor(() => expect(requests.at(-1)?.params).toMatchObject({ status: "PENDING", size: 10 }))
  })

  it("explains missing areas instead of showing 0 complaints", async () => {
    const requests = fakeBackend({ ...loggedIn("PERSONNEL"), "GET /tenant/bill": total(0), "GET /tenant/customer": total(3) })
    openApp("/provider/dashboard")
    expect(await screen.findAllByText(/No areas are assigned to you yet/)).toHaveLength(2)
    expect(screen.queryByRole("list", { name: "Complaints by status" })).not.toBeInTheDocument()
    expect(requests.some(({ url }) => url === "/tenant/complaint" || url === "/tenant/staff")).toBe(false)
  })
})

it("management sees invoices by status from all pages", async () => {
  const invoice = (tenantBillingId: number, billingStatus: string) => ({ tenantBillingId, billingStatus, amount: 1, dueDate: "", billingDate: "" })
  fakeBackend({
    ...loggedIn("MANAGEMENT"), "GET /platform/staff": ({ params }) => total(params.role === "TECHNICIAN" ? 6 : 1),
    "GET /platform/tenant-billing/page/0": { data: { ...pageOf({ tenantId: TENANT_A, providerName: "Alpha", bills: [invoice(1, "PAID"), invoice(2, "DUE")] }), last: false } },
    "GET /platform/tenant-billing/page/1": { data: pageOf({ tenantId: TENANT_B, providerName: "Beta", bills: [invoice(3, "PAID")] }) },
  })
  openApp("/dashboard")
  await screen.findByRole("list", { name: "Provider invoices by status" })
  expect(rows("Provider invoices by status")).toEqual(["Pending0", "Due1", "Paid2"])
  expect(rows("Staff by role")).toContain("Technician6")
  expect(screen.getAllByText("Could not be loaded").length).toBeGreaterThan(0) // providers and others have no answer here: an error is never shown as 0
})

it("a city head sees the installations of all own cities", async () => {
  fakeBackend({
    ...loggedIn("CITY_HEAD", { locations: [{ type: "CITY", id: 1, name: "Panaji" }, { type: "CITY", id: 2, name: "Mapusa" }] }), ...providers,
    "GET /platform/city-head/all": ({ params }) => total(params.connectionStatus === "PENDING" ? 2 : 10),
    "GET /platform/city-head/assigned": { data: pageOf({ requestId: 1, requestStatus: "ASSIGNED" }) }, "GET /platform/crm/customer": total(0),
  })
  openApp("/dashboard")
  const waiting = await screen.findByText("Customers waiting for a meter")
  await waitFor(() => expect(waiting.parentElement).toHaveTextContent("Customers waiting for a meter4"))
  expect(screen.getByText("Installed meters").parentElement).toHaveTextContent("Installed meters20")
})

it("a technician sees the open work of both kinds", async () => {
  const address = { addressLine: "12 Hill Road", area: "Altinho", city: "Panaji", district: "North Goa", state: "Goa", pincode: "403001" }
  fakeBackend({
    ...loggedIn("TECHNICIAN"), ...providers,
    "GET /platform/technician/1": { data: pageOf({ meterConnectionRequestId: 1, requestStatus: "ASSIGNED", customerName: "Deep", meterType: "Household", address }, { meterConnectionRequestId: 2, requestStatus: "COMPLETED", address }) },
    "GET /platform/technician/complaints": { data: pageOf({ complaintId: 5, status: "IN_PROGRESS", description: "No power", customerName: "Atharva", address }, { complaintId: 6, status: "RESOLVED", address }) },
  })
  openApp("/dashboard")
  expect(await screen.findByRole("link", { name: /Fix: No power/ })).toHaveAttribute("href", `/my-complaints?provider=${TENANT_A}`)
  expect(screen.getByRole("link", { name: /Install: Household/ })).toBeVisible()
})

it("a biller sees readings that wait for a bill", async () => {
  fakeBackend({
    ...loggedIn("BILLER", { locations: [area] }), ...providers, "GET /platform/biller": total(9), "GET /platform/biller/bills": total(0),
    "GET /platform/biller/meter/meter-readings/biller/1": { data: pageOf({ meterReadingId: 1, billed: false, meterNo: "E9B105CEF7", customerName: "Atharva", billingMonth: "2026-12" }, { meterReadingId: 2, billed: true }) },
  })
  openApp("/dashboard")
  expect(await screen.findByRole("link", { name: /Atharva/ })).toHaveAttribute("href", `/meters?provider=${TENANT_A}&area=Altinho&meter=E9B105CEF7`)
  expect(await screen.findByText("No bills in the last six months.")).toBeVisible()
})

it("a CRM agent sees the newest customers", async () => {
  fakeBackend({ ...loggedIn("CRM_AGENT"), ...providers, "GET /platform/crm/customer": { data: { ...pageOf({ customerId: 3, customerName: "Atharva", customerEmail: "a@electrohub.com" }), totalElements: 26 } } })
  openApp("/dashboard")
  expect(await screen.findByText("Customers: 26")).toBeVisible()
  expect(screen.getByRole("link", { name: /Atharva/ })).toHaveAttribute("href", `/customers?provider=${TENANT_A}&customer=3`)
})
