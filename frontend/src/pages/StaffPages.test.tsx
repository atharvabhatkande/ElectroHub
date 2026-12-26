import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf } from "@/test/fakeBackend"

const person = (staffId: number, role: string, enabled = true) => ({ staffId, fullName: `Person ${staffId}`, email: `p${staffId}@electrohub.com`, role, enabled })

describe("platform staff", () => {
  const list = pageOf(person(1, "MANAGEMENT"), person(2, "SALES"), person(3, "BILLER", false))

  it("shows the staff, and status actions only for lower roles", async () => {
    fakeBackend({ ...loggedIn("MANAGEMENT"), "GET /platform/staff": { data: list }, "GET /platform/state": { data: pageOf() } })
    openApp("/staff")
    expect(await screen.findByText("p2@electrohub.com")).toBeVisible()
    expect(within(screen.getByRole("row", { name: /p3@/ })).getByText("Disabled")).toBeVisible()
    expect(screen.getByRole("button", { name: "Disable p2@electrohub.com" })).toBeVisible()
    expect(screen.getByRole("button", { name: "Enable p3@electrohub.com" })).toBeVisible()
    expect(screen.queryByRole("button", { name: "Disable p1@electrohub.com" })).not.toBeInTheDocument()
  })

  it("a head sees details but cannot change accounts", async () => {
    fakeBackend({ ...loggedIn("CITY_HEAD"), "GET /platform/staff": { data: pageOf(person(3, "BILLER")) }, "GET /platform/city": { data: pageOf() } })
    openApp("/staff")
    expect(await screen.findByRole("button", { name: "Details of p3@electrohub.com" })).toBeVisible()
    expect(screen.queryByRole("button", { name: /^Disable/ })).not.toBeInTheDocument()
  })

  it("asks before it disables an account, and loads the list again", async () => {
    let enabled = true
    const requests = fakeBackend({
      ...loggedIn("MANAGEMENT"),
      "GET /platform/state": { data: pageOf() },
      "GET /platform/staff": () => ({ data: pageOf(person(2, "SALES", enabled)) }),
      "PATCH /platform/staff/2/status": () => {
        enabled = false
        return { data: person(2, "SALES", false) }
      },
    })
    openApp("/staff")
    await userEvent.click(await screen.findByRole("button", { name: "Disable p2@electrohub.com" }))
    expect(requests.some(({ method }) => method === "PATCH")).toBe(false)
    await userEvent.click(within(screen.getByRole("alertdialog")).getByRole("button", { name: "Disable account" }))
    expect(await screen.findByRole("button", { name: "Enable p2@electrohub.com" })).toBeVisible()
    expect(requests.find(({ method }) => method === "PATCH")?.body).toEqual({ enabled: false })
  })

  it("shows the reason if the change is refused", async () => {
    fakeBackend({
      ...loggedIn("MANAGEMENT"), "GET /platform/state": { data: pageOf() }, "GET /platform/staff": { data: pageOf(person(2, "SALES")) },
      "PATCH /platform/staff/2/status": { status: 403, message: "Not your staff" },
    })
    openApp("/staff")
    await userEvent.click(await screen.findByRole("button", { name: "Disable p2@electrohub.com" }))
    await userEvent.click(screen.getByRole("button", { name: "Disable account" }))
    expect(await within(screen.getByRole("alertdialog")).findByText("Not your staff")).toBeVisible()
  })

  it("filters by location, and a new state removes the chosen district", async () => {
    const state = (stateId: number, stateName: string) => ({ stateId, stateName, stateHeadEmail: "h@electrohub.com" })
    const requests = fakeBackend({
      ...loggedIn("MANAGEMENT"),
      "GET /platform/staff": { data: list },
      "GET /platform/state": { data: pageOf(state(1, "Goa"), state(2, "Kerala")) },
      "GET /platform/district": {
        data: pageOf(
          { districtId: 5, districtName: "North Goa", districtHeadEmail: "d@electrohub.com", state: state(1, "Goa") },
          { districtId: 6, districtName: "Idukki", districtHeadEmail: "d@electrohub.com", state: state(2, "Kerala") },
        ),
      },
      "GET /platform/city": { data: pageOf() },
    })
    const lastParams = () => requests.findLast(({ url }) => url === "/platform/staff")?.params
    openApp("/staff")
    const district = await screen.findByLabelText("District")
    expect(district).toBeDisabled()
    await screen.findByRole("option", { name: "Goa" })
    await userEvent.selectOptions(screen.getByLabelText("State"), "Goa")
    await screen.findByRole("option", { name: "North Goa" })
    expect(screen.queryByRole("option", { name: "Idukki" })).not.toBeInTheDocument()
    await userEvent.selectOptions(district, "North Goa")
    await waitFor(() => expect(lastParams()).toMatchObject({ stateId: "1", districtId: "5", page: 0 }))
    await userEvent.selectOptions(screen.getByLabelText("State"), "Kerala")
    await waitFor(() => expect(lastParams()).toMatchObject({ stateId: "2" }))
    expect(lastParams()?.districtId).toBeUndefined()
  })
})

describe("provider staff", () => {
  it("sends the filters to the backend and starts again on page 1", async () => {
    const requests = fakeBackend({
      ...loggedIn("POC"),
      "GET /tenant/staff": ({ params }) => ({ data: { ...pageOf(person(2, "MANAGER")), page: params.page, totalElements: 30, totalPages: 3, last: false } }),
    })
    openApp("/provider/staff")
    await userEvent.click(await screen.findByRole("button", { name: "Next page" }))
    await screen.findByText("Page 2 of 3")
    await userEvent.type(screen.getByLabelText("Search name or email"), "ravi")
    await userEvent.selectOptions(screen.getByLabelText("Role"), "MANAGER")
    await userEvent.selectOptions(screen.getByLabelText("Status"), "false")
    await waitFor(() => expect(requests.at(-1)?.params).toMatchObject({ search: "ravi", role: "MANAGER", enabled: "false", page: 0 }))
  })

  it("an operational head cannot change the contact person", async () => {
    fakeBackend({ ...loggedIn("OPERATIONAL_HEAD"), "GET /tenant/staff": { data: pageOf(person(1, "POC"), person(2, "MANAGER")) } })
    openApp("/provider/staff")
    expect(await screen.findByRole("button", { name: "Disable p2@electrohub.com" })).toBeVisible()
    expect(screen.queryByRole("button", { name: "Disable p1@electrohub.com" })).not.toBeInTheDocument()
  })

  it("explains an empty list and an error", async () => {
    let answer: object = { data: pageOf() }
    fakeBackend({ ...loggedIn("POC"), "GET /tenant/staff": () => answer })
    openApp("/provider/staff")
    expect(await screen.findByText("No staff found")).toBeVisible()
    answer = { status: 403, message: "Not allowed here" }
    await userEvent.selectOptions(screen.getByLabelText("Role"), "MANAGER")
    expect(await screen.findByText("Not allowed here")).toBeVisible()
  })
})
