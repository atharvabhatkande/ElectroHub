import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf, TENANT_A, TENANT_B } from "@/test/fakeBackend"

const dialog = () => within(screen.getByRole("dialog"))
const providers = { "GET /platform/providers": { data: pageOf({ tenantId: TENANT_A, providerName: "Alpha Power" }, { tenantId: TENANT_B, providerName: "Beta Power" }) } }
const place = { stateId: 1, stateName: "Goa", districtId: 2, districtName: "North Goa", cityId: 3, cityName: "Panaji", areaId: 4, areaName: "Altinho", pincode: "403001" }
const row = (customerId: number, customerName: string) => ({ customerId, customerName, customerEmail: `c${customerId}@electrohub.com`, mobileNo: "9876543210", active: true })
const address = { addressId: 7, state: "Goa", district: "North Goa", city: "Panaji", area: "Altinho", pincode: "403001", addressLine: "12 Hill Road", landMark: null }
const details = (...connections: object[]) => ({ ...row(5, "Swapnil Patil"), addresses: [address], connections })
const offer = { meterTypeId: 3, meterName: "Household", description: "Homes", ratePerUnit: 8.55, fixedCharge: 50 }

describe("customers of the service company", () => {
  it("asks for a provider, and never shows customers of the previous one", async () => {
    const requests = fakeBackend({
      ...loggedIn("CRM_AGENT"), ...providers,
      "GET /platform/crm/tenant/locations": { data: pageOf(place) },
      "GET /platform/crm/customer": ({ params }) =>
        params.tenantId === TENANT_A ? { data: pageOf(row(1, "Customer of Alpha")) } : new Promise(() => {}), // the answer for Beta never arrives
    })
    openApp("/customers")
    expect(await screen.findByText("Every provider has its own customers, locations and meter types.")).toBeVisible()
    expect(requests.some(({ url }) => url === "/platform/crm/customer")).toBe(false)
    await userEvent.selectOptions(screen.getByLabelText("Provider"), "Alpha Power")
    expect(await screen.findByRole("cell", { name: "Customer of Alpha" })).toBeVisible()
    await userEvent.selectOptions(screen.getByLabelText("Provider"), "Beta Power")
    await waitFor(() => expect(requests.at(-1)?.params.tenantId).toBe(TENANT_B))
    expect(screen.queryByText("Customer of Alpha")).not.toBeInTheDocument()
  })

  it("sends search, filters and page to the backend", async () => {
    const requests = fakeBackend({
      ...loggedIn("CRM_AGENT"), ...providers,
      "GET /platform/crm/tenant/locations": { data: pageOf(place) },
      "GET /platform/crm/customer": ({ params }) => ({ data: { ...pageOf(row(1, "Atharva")), page: params.page, totalElements: 125, totalPages: 13, last: false } }),
    })
    const lastParams = () => requests.findLast(({ url }) => url === "/platform/crm/customer")?.params
    openApp(`/customers?provider=${TENANT_A}`)
    await userEvent.click(await screen.findByRole("button", { name: "Next page" }))
    expect(await screen.findByText("Page 2 of 13")).toBeVisible()
    await screen.findByRole("option", { name: "Panaji (North Goa)" })
    await userEvent.selectOptions(screen.getByLabelText("City"), "Panaji (North Goa)")
    await userEvent.selectOptions(screen.getByLabelText("Area"), "Altinho")
    await userEvent.type(screen.getByLabelText("Search name, email or mobile"), "asha")
    await waitFor(() => expect(lastParams()).toMatchObject({ tenantId: TENANT_A, page: 0, size: 10, cityId: "3", areaId: "4", search: "asha" }))
  })

  it("registers a customer and opens the details", async () => {
    let isRegistered = false
    const requests = fakeBackend({
      ...loggedIn("CRM_AGENT"), ...providers,
      "GET /platform/crm/tenant/locations": { data: pageOf(place) },
      "GET /platform/crm/customer": { data: pageOf() },
      "GET /platform/crm/customer/5": { data: details() },
      "POST /platform/crm/customer/on-board": () => {
        if (!isRegistered) {
          isRegistered = true
          return { status: 404, message: "User not found" }
        }
        return { data: { message: "ok", id: 5 } }
      },
    })
    openApp(`/customers?provider=${TENANT_A}`)
    await userEvent.click(await screen.findByRole("button", { name: "Register customer" }))
    await userEvent.type(dialog().getByLabelText("Email of the account"), "c5@electrohub.com")
    await userEvent.type(dialog().getByLabelText("Name"), "Swapnil Patil")
    await userEvent.type(dialog().getByLabelText("Mobile number"), "12")
    await userEvent.type(dialog().getByLabelText("House and street"), "12 Hill Road")
    await userEvent.click(dialog().getByRole("button", { name: "Register customer" }))
    expect(await dialog().findByText("Enter 10 to 15 digits, without spaces")).toBeVisible()
    expect(dialog().getAllByText("Please choose", { selector: "p" })).toHaveLength(4)

    await userEvent.clear(dialog().getByLabelText("Mobile number"))
    await userEvent.type(dialog().getByLabelText("Mobile number"), "9876543210")
    await userEvent.selectOptions(dialog().getByLabelText("State"), "Goa")
    await userEvent.selectOptions(dialog().getByLabelText("District"), "North Goa")
    await userEvent.selectOptions(dialog().getByLabelText("City"), "Panaji")
    await userEvent.selectOptions(dialog().getByLabelText("Area"), "Altinho")
    await userEvent.click(dialog().getByRole("button", { name: "Register customer" }))
    expect(await dialog().findByText(/There is no account with this email/)).toBeVisible()
    await userEvent.click(dialog().getByRole("button", { name: "Register customer" }))
    expect(await screen.findByRole("heading", { name: "Swapnil Patil" })).toBeVisible()
    expect(requests.find(({ method, url }) => method === "POST" && url === "/platform/crm/customer/on-board")?.body).toEqual({
      tenantId: TENANT_A, username: "c5@electrohub.com", customerName: "Swapnil Patil", mobileNo: "9876543210", stateId: 1, districtId: 2, cityId: 3, areaId: 4, addressLine: "12 Hill Road",
    })
  })

  it("requests a meter once, after showing the price", async () => {
    let connections: object[] = []
    const requests = fakeBackend({
      ...loggedIn("CRM_AGENT"), ...providers,
      "GET /platform/crm/customer/5": () => ({ data: details(...connections) }),
      "GET /platform/crm/tenant/meter-details": { data: pageOf(offer) },
      "POST /platform/crm/meter-connection": () => {
        connections = [{ connectionId: 1, addressId: 7, meterTypeId: 3, meterType: "Household", connectionStatus: "PENDING", customerMeterId: null, meterNo: null }]
        return { data: { message: "ok" } }
      },
    })
    openApp(`/customers?provider=${TENANT_A}&customer=5`)
    await userEvent.click(await screen.findByRole("button", { name: "Request a meter" }))
    await dialog().findByRole("option", { name: "Household" })
    await userEvent.selectOptions(dialog().getByLabelText("Meter type"), "Household")
    expect(dialog().getByText("₹8.55/kWh")).toBeVisible()
    await userEvent.click(dialog().getByRole("button", { name: "Request meter" }))
    expect(await screen.findByText("Given when the meter is installed")).toBeVisible()
    expect(screen.queryByRole("button", { name: "Request a meter" })).not.toBeInTheDocument()
    expect(requests.find(({ method, url }) => method === "POST" && url === "/platform/crm/meter-connection")?.body)
      .toEqual({ tenantId: TENANT_A, customerEmail: "c5@electrohub.com", addressId: 7, meterTypeId: 3 })
  })
})

describe("customers of the provider", () => {
  it("shows details, but no action that changes something", async () => {
    fakeBackend({
      ...loggedIn("PERSONNEL"),
      "GET /tenant/area/page/0": { data: [] },
      "GET /tenant/customer": { data: pageOf(row(5, "Swapnil Patil")) },
      "GET /tenant/customer/5": { data: details() },
    })
    openApp("/provider/customers")
    expect(screen.queryByRole("button", { name: /Register|Invite/ })).not.toBeInTheDocument()
    await userEvent.click(await screen.findByRole("button", { name: "Details of c5@electrohub.com" }))
    expect(await screen.findByText("12 Hill Road, Altinho, Panaji, North Goa, Goa 403001")).toBeVisible()
    expect(screen.getByText("No meter was requested yet.")).toBeVisible()
    expect(screen.queryByRole("button", { name: /Request|Change/ })).not.toBeInTheDocument()
  })

  it("shows an error of the backend instead of details", async () => {
    fakeBackend({ ...loggedIn("MANAGER"), "GET /tenant/area/page/0": { data: [] }, "GET /tenant/customer/99": { status: 404, message: "Customer Not found" } })
    openApp("/provider/customers?customer=99")
    expect(await screen.findByText("Customer Not found")).toBeVisible()
  })
})

it("compares rates and areas of the providers", async () => {
  const requests = fakeBackend({
    ...loggedIn("CRM_AGENT"), ...providers,
    "GET /platform/crm/tenant/meter-details": ({ params }) => ({ data: params.tenantId === TENANT_A ? pageOf({ ...offer, meterTypeId: 4, meterName: "Shop", ratePerUnit: 12 }, offer) : pageOf() }),
    "GET /platform/crm/tenant/locations": ({ params }) => ({ data: params.tenantId === TENANT_A ? pageOf(place) : pageOf() }),
  })
  openApp("/compare-providers")
  const alpha = within(await screen.findByRole("region", { name: "Alpha Power" }))
  const beta = within(screen.getByRole("region", { name: "Beta Power" }))
  await alpha.findByText("₹12.00/kWh")
  expect(alpha.getAllByRole("row").slice(1).map((line) => line.textContent)).toEqual(["HouseholdHomes₹8.55/kWh₹50.00", "ShopHomes₹12.00/kWh₹50.00"])
  expect(await beta.findByText("This provider has no meter types yet.")).toBeVisible()
  await userEvent.type(screen.getByLabelText("Area, city or pincode"), "altinho")
  await waitFor(() => expect(requests.at(-1)?.params.search).toBe("altinho"))
  expect(await alpha.findByText("Altinho, Panaji (403001)")).toBeVisible()
  await userEvent.click(screen.getByRole("button", { name: "Remove Beta Power" }))
  expect(screen.queryByRole("region", { name: "Beta Power" })).not.toBeInTheDocument()
})
