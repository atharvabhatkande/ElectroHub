import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import { getLastMonths } from "@/lib/format"
import { fakeBackend, loggedIn, openApp, pageOf, TENANT_A } from "@/test/fakeBackend"

const bill = {
  billId: 12, billNumber: "5315817DB5", customerName: "Swapnil Patil", customerEmail: "c@electrohub.com", meterNumber: "E9B105CEF7", meterType: "Household", billingMonth: "2026-11",
  previousReading: 100, currentReading: 223, unitsConsumed: 123, ratePerUnit: 8.55, amount: 1051.65, taxPercent: 18, tax: 189.3, fixedCharge: 50, totalAmount: 1290.95,
  billStatus: "PENDING", generatedAt: "2026-11-26T12:08:52", dueDate: "2026-12-26T12:08:52",
}
const providers = { "GET /platform/providers": { data: pageOf({ tenantId: TENANT_A, providerName: "Alpha Power" }) } }
const billerSession = () => loggedIn("BILLER", { locations: [{ type: "AREA", id: 1, name: "Altinho" }] })

describe("biller", () => {
  it("sends the filters and the order to the backend", async () => {
    const requests = fakeBackend({ ...billerSession(), ...providers, "GET /platform/biller/bills": { data: pageOf(bill) } })
    openApp("/bills")
    expect(await screen.findByText("Swapnil Patil")).toBeVisible()
    await userEvent.type(screen.getByLabelText("Complete meter number"), "e9b105cef7")
    await userEvent.selectOptions(screen.getByLabelText("Month"), getLastMonths(1)[0])
    await userEvent.selectOptions(screen.getByLabelText("Status"), "Pending")
    await userEvent.click(screen.getByRole("button", { name: "Total" }))
    await waitFor(() =>
      expect(requests.at(-1)?.params).toMatchObject({
        tenantId: TENANT_A, areaName: "Altinho", meterNo: "E9B105CEF7", month: getLastMonths(1)[0], status: "PENDING", name: "totalAmount", sortDirection: "asc", page: 0,
      }),
    )
  })

  it("asks before it sends a bill again, and does not promise that it arrives", async () => {
    let status = 503
    const requests = fakeBackend({
      ...billerSession(), ...providers, "GET /platform/biller/bills/12": { data: bill },
      [`POST /platform/biller/bills/12/email?tenantId=${TENANT_A}`]: () => (status === 503 ? { status, message: "The email could not be sent" } : { data: { message: "ok" } }),
    })
    openApp(`/bills?provider=${TENANT_A}&bill=12`)
    await userEvent.click(await screen.findByRole("button", { name: "Send again" }))
    expect(requests.some(({ url }) => url.includes("/email"))).toBe(false)
    const question = within(screen.getByRole("alertdialog"))
    await userEvent.click(question.getByRole("button", { name: "Send email" }))
    expect(await question.findByText("The email could not be sent")).toBeVisible()
    status = 200
    await userEvent.click(question.getByRole("button", { name: "Send email" }))
    expect(await screen.findByText("The email was handed to the mail server")).toBeVisible()
  })
})

describe("customer", () => {
  const meter = { customerMeterId: 3, meterNo: "E9B105CEF7", meterStatus: "ACTIVE", initialReading: 100, installationDate: "2026-11-20T10:00:00", meterType: "Household", meterDescription: "Homes", customerArea: "Altinho" }
  const customer = () => ({ ...loggedIn("CUSTOMER"), ...providers, "GET /platform/customer/meters": { data: pageOf(meter) } })

  it("opens the bills of one own meter", async () => {
    const requests = fakeBackend({
      ...customer(), "GET /platform/customer/bills": { data: pageOf(bill) },
      "GET /platform/customer/profile": { data: { customerId: 1, customerName: "Atharva", customerEmail: "c@electrohub.com", mobileNo: "9876543210", active: true, addresses: [], connections: [] } },
    })
    openApp("/customer/meters")
    await userEvent.click(await screen.findByRole("link", { name: "Bills of meter E9B105CEF7" }))
    expect(await screen.findByText("₹1,290.95")).toBeVisible()
    expect(requests.find(({ url }) => url === "/platform/customer/bills")?.params).toMatchObject({ tenantId: TENANT_A, meterNo: "E9B105CEF7" })
    expect(requests.some(({ url }) => url.startsWith("/platform/biller"))).toBe(false)
    expect(screen.queryByRole("button", { name: /pay/i })).not.toBeInTheDocument()
  })

  it("shows the stored numbers of a bill, also if they do not fit together", async () => {
    // Impossible numbers prove that the page calculates nothing
    fakeBackend({ ...customer(), "GET /platform/customer/bills/12": { data: { ...bill, unitsConsumed: 7, amount: 1.11, tax: 2.22, totalAmount: 9.99 } } })
    openApp(`/customer/bills?provider=${TENANT_A}&bill=12`)
    const charges = within(await screen.findByRole("table", { name: "Your charges" }))
    expect(charges.getAllByRole("cell").map((cell) => cell.textContent)).toEqual(["₹1.11", "₹2.22", "₹50.00", "₹9.99"])
    expect(charges.getByText("7 kWh at ₹8.55/kWh")).toBeVisible()
    expect(screen.getByRole("heading", { name: "Alpha Power" })).toBeVisible()
    expect(screen.queryByRole("button", { name: "Send again" })).not.toBeInTheDocument()
  })

  it("shows the message for the bill of somebody else", async () => {
    fakeBackend({ ...customer(), "GET /platform/customer/bills/99": { status: 404, message: "Meter Bill Not found" } })
    openApp(`/customer/bills?provider=${TENANT_A}&bill=99`)
    expect(await screen.findByText("Meter Bill Not found")).toBeVisible()
  })
})

describe("provider", () => {
  it.each(["POC", "PERSONNEL"])("%s reads the bills of one customer and changes nothing", async (role) => {
    const requests = fakeBackend({
      ...loggedIn(role, { providerName: "Alpha Power" }), "GET /tenant/bill": { data: pageOf(bill) }, "GET /tenant/bill/12": { data: bill },
      "GET /tenant/customer/3": { data: { customerId: 3, customerName: "Swapnil Patil", addresses: [], connections: [] } },
    })
    openApp("/provider/bills?customer=3")
    expect(await screen.findByText("Only Swapnil Patil")).toBeVisible()
    expect(requests.find(({ url }) => url === "/tenant/bill")?.params.customerId).toBe("3")
    await userEvent.click(await screen.findByRole("button", { name: "Details of bill 5315817DB5" }))
    expect(await screen.findByRole("heading", { name: "Alpha Power" })).toBeVisible()
    expect(screen.queryByRole("button", { name: "Send again" })).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole("button", { name: "All bills" }))
    await userEvent.click(await screen.findByRole("button", { name: "Remove filter: Only Swapnil Patil" }))
    await waitFor(() => expect(requests.at(-1)?.params.customerId).toBeUndefined())
  })
})
