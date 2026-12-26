import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf } from "@/test/fakeBackend"

const dialog = () => within(screen.getByRole("dialog"))
const dialogClosed = () => waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument())

describe("locations", () => {
  const goa = { stateId: 1, stateName: "Goa" }
  const kerala = { stateId: 2, stateName: "Kerala" }
  const cities = [
    { ...goa, districts: [{ districtId: 5, districtName: "North Goa", cities: [{ cityId: 9, cityName: "Panaji" }] }] },
    { ...kerala, districts: [{ districtId: 6, districtName: "Idukki", cities: [{ cityId: 8, cityName: "Munnar" }] }] },
  ]

  it("adds a state and loads the list again", async () => {
    const states = [goa]
    const requests = fakeBackend({
      ...loggedIn("OPERATIONAL_HEAD"),
      "GET /tenant/state/page/0": () => ({ data: states }),
      "POST /tenant/state": () => {
        states.push(kerala)
        return { data: { message: "ok" } }
      },
    })
    openApp("/provider/locations")
    expect(await screen.findByRole("cell", { name: "Goa" })).toBeVisible()
    await userEvent.click(screen.getByRole("button", { name: "Add state" }))
    await userEvent.type(dialog().getByLabelText("Name"), "Kerala{Enter}")
    expect(await screen.findByRole("cell", { name: "Kerala" })).toBeVisible()
    expect(requests.find(({ method, url }) => method === "POST" && url === "/tenant/state")?.body).toEqual({ stateName: "Kerala" })
  })

  it("adds an area with dependent state, district and city", async () => {
    const requests = fakeBackend({
      ...loggedIn("POC"),
      "GET /tenant/state/page/0": { data: [] },
      "GET /tenant/area/page/0": { data: [] },
      "GET /tenant/city/page/0": { data: cities },
      "POST /tenant/area": { data: { message: "ok" } },
    })
    openApp("/provider/locations")
    await userEvent.click(await screen.findByRole("tab", { name: "Areas" }))
    await userEvent.click(screen.getByRole("button", { name: "Add area" }))
    await dialog().findByRole("option", { name: "Goa" })
    expect(dialog().getByLabelText("City")).toBeDisabled()
    await userEvent.selectOptions(dialog().getByLabelText("State"), "Goa")
    await userEvent.selectOptions(dialog().getByLabelText("District"), "North Goa")
    await userEvent.selectOptions(dialog().getByLabelText("City"), "Panaji")
    await userEvent.selectOptions(dialog().getByLabelText("State"), "Kerala")
    expect(dialog().getByLabelText("District")).toHaveValue("")
    expect(dialog().getByLabelText("City")).toBeDisabled()
    await userEvent.selectOptions(dialog().getByLabelText("District"), "Idukki")
    await userEvent.type(dialog().getByLabelText("Name"), "Top Station")
    await userEvent.type(dialog().getByLabelText("Pincode"), "12{Enter}")
    expect(await dialog().findByText("Please choose", { selector: "p" })).toBeVisible()
    expect(dialog().getByText("A pincode has 6 digits")).toBeVisible()
    await userEvent.selectOptions(dialog().getByLabelText("City"), "Munnar")
    await userEvent.clear(dialog().getByLabelText("Pincode"))
    await userEvent.type(dialog().getByLabelText("Pincode"), "685612{Enter}")
    await dialogClosed()
    expect(requests.find(({ method, url }) => method === "POST" && url === "/tenant/area")?.body).toEqual({ areaName: "Top Station", pincode: "685612", cityId: 8 })
  })

  it("loads more than 100 records, although the list has no total", async () => {
    const states = Array.from({ length: 130 }, (_, index) => ({ stateId: index + 1, stateName: `State ${index + 1}` }))
    fakeBackend({
      ...loggedIn("POC"),
      "GET /tenant/state/page/0": { data: states.slice(0, 100) },
      "GET /tenant/state/page/1": { data: states.slice(100) },
    })
    openApp("/provider/locations")
    expect(await screen.findByText("Page 1 of 13")).toBeVisible()
    await userEvent.type(screen.getByLabelText("Search state"), "State 129")
    expect(await screen.findByText("Page 1 of 1")).toBeVisible()
    expect(screen.getByRole("cell", { name: "State 129" })).toBeVisible()
  })
})

describe("meter types", () => {
  const household = { meterTypeId: 3, meterTypeName: "Household", description: "Homes", ratePerUnit: 8.5525, fixedCharge: 50, photosRequired: 2, photosInterval: 5 }

  it("shows the rate with its unit and changes it", async () => {
    const requests = fakeBackend({
      ...loggedIn("OPERATIONAL_HEAD"), "GET /tenant/meter-type/page/0": { data: [household] }, "PATCH /tenant/meter-type": { data: { message: "ok" } },
    })
    openApp("/provider/meter-types")
    expect(await screen.findByText("₹8.5525/kWh")).toBeVisible()
    expect(screen.getByText("₹50.00")).toBeVisible()
    await userEvent.click(screen.getByRole("button", { name: "Change Household" }))
    await userEvent.clear(dialog().getByLabelText("Rate (₹ per kWh)"))
    await userEvent.type(dialog().getByLabelText("Rate (₹ per kWh)"), "9{Enter}")
    await dialogClosed()
    expect(requests.find(({ method }) => method === "PATCH")?.body)
      .toEqual({ meterTypeId: 3, meterName: "Household", description: "Homes", ratePerUnit: 9, fixedCharge: 50, photosRequired: 2, photosInterval: 5 })
  })

  it("checks the numbers like the backend before it creates a meter type", async () => {
    const requests = fakeBackend({ ...loggedIn("POC"), "GET /tenant/meter-type/page/0": { data: [] }, "POST /tenant/meter-type": { data: { message: "ok" } } })
    openApp("/provider/meter-types")
    expect(await screen.findByText("No meter types")).toBeVisible()
    await userEvent.click(screen.getByRole("button", { name: "Add meter type" }))
    const type = async (label: string, text: string) => {
      await userEvent.clear(dialog().getByLabelText(label))
      await userEvent.type(dialog().getByLabelText(label), text)
    }
    await type("Name", "Shop")
    await type("Description", "Small shops")
    await type("Rate (₹ per kWh)", "0")
    await type("Fixed charge per bill (₹)", "-1")
    await type("Photos per reading", "1.5")
    await userEvent.click(dialog().getByRole("button", { name: "Save" }))
    expect(await dialog().findByText("Must be more than 0")).toBeVisible()
    expect(dialog().getByText(/Enter an amount such as 50/)).toBeVisible()
    expect(dialog().getByText("Enter a whole number, 0 or more")).toBeVisible()
    await type("Rate (₹ per kWh)", "7.12345")
    expect(await dialog().findByText(/at most 4 decimals/)).toBeVisible()
    await type("Rate (₹ per kWh)", "7.1234")
    await type("Fixed charge per bill (₹)", "0")
    await type("Photos per reading", "0")
    await userEvent.click(dialog().getByRole("button", { name: "Save" }))
    await dialogClosed()
    expect(requests.find(({ method, url }) => method === "POST" && url === "/tenant/meter-type")?.body)
      .toEqual({ meterName: "Shop", description: "Small shops", ratePerUnit: 7.1234, fixedCharge: 0, photosRequired: 0, photosInterval: 0 })
  })
})

describe("call centres", () => {
  const centre = { bpoId: 4, bpoName: "Goa centre", stateId: 1, stateName: "Goa", active: true }
  const person = (staffId: number, fullName: string, role: string) => ({ staffId, fullName, email: `p${staffId}@electrohub.com`, role, enabled: true })
  const place = (areaId: number, areaName: string) => ({ stateId: 1, stateName: "Goa", districtId: 5, districtName: "North Goa", cityId: 9, cityName: "Panaji", areaId, areaName, pincode: "403001" })

  it("offers only states without a call centre", async () => {
    const requests = fakeBackend({
      ...loggedIn("POC"),
      "GET /tenant/bpo": { data: pageOf(centre) },
      "GET /tenant/state/page/0": { data: [{ stateId: 1, stateName: "Goa" }, { stateId: 2, stateName: "Kerala" }] },
      "POST /tenant/bpo": { data: { message: "ok" } },
    })
    openApp("/provider/call-centres")
    await screen.findByRole("cell", { name: "Goa centre" })
    await userEvent.click(screen.getByRole("button", { name: "Add call centre" }))
    await dialog().findByRole("option", { name: "Kerala" })
    expect(dialog().queryByRole("option", { name: "Goa" })).not.toBeInTheDocument()
    await userEvent.type(dialog().getByLabelText("Name"), "Kerala centre")
    await userEvent.selectOptions(dialog().getByLabelText("State"), "Kerala")
    await userEvent.click(dialog().getByRole("button", { name: "Save" }))
    await dialogClosed()
    expect(requests.find(({ method, url }) => method === "POST" && url === "/tenant/bpo")?.body).toEqual({ bpoName: "Kerala centre", stateId: 2 })
  })

  it("assigns areas of the own state and keeps the old ones", async () => {
    const areaIds = [11]
    const requests = fakeBackend({
      ...loggedIn("OPERATIONAL_HEAD"),
      "GET /tenant/bpo": { data: pageOf(centre) },
      "GET /tenant/staff": { data: pageOf(person(1, "Swapnil", "POC"), person(2, "Siddhi", "PERSONNEL"), person(3, "Deep", "MANAGER")) },
      "GET /tenant/bpo/4/staff": () => ({ data: [{ staff: person(2, "Siddhi", "PERSONNEL"), areas: areaIds.map((id) => place(id, id === 11 ? "Altinho" : "Miramar")) }] }),
      "GET /tenant/area/page/0": {
        data: [
          { stateId: 1, stateName: "Goa", districts: [{ districtId: 5, districtName: "North Goa", cities: [{ cityId: 9, cityName: "Panaji", areas: [{ areaId: 11, areaName: "Altinho", pincode: "1" }, { areaId: 12, areaName: "Miramar", pincode: "1" }] }] }] },
          { stateId: 2, stateName: "Kerala", districts: [{ districtId: 6, districtName: "Idukki", cities: [{ cityId: 8, cityName: "Munnar", areas: [{ areaId: 20, areaName: "Top Station", pincode: "1" }] }] }] },
        ],
      },
      "PUT /tenant/bpo/4/staff/2": ({ body }) => {
        areaIds.splice(0, 9, ...(body as { areaIds: number[] }).areaIds)
        return { data: { message: "ok" } }
      },
    })
    openApp("/provider/call-centres")
    await userEvent.click(await screen.findByRole("button", { name: "Staff and areas of Goa centre" }))
    expect(await screen.findByRole("cell", { name: "Altinho (Panaji)" })).toBeVisible()
    expect(within(screen.getByRole("row", { name: /Deep/ })).getByText("None, sees no complaints")).toBeVisible()
    expect(screen.queryByText("Swapnil")).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole("button", { name: "Choose areas of p2@electrohub.com" }))
    expect(await dialog().findByLabelText("Altinho (Panaji)")).toBeChecked()
    expect(dialog().queryByLabelText("Top Station (Munnar)")).not.toBeInTheDocument()
    await userEvent.click(dialog().getByLabelText("Miramar (Panaji)"))
    await userEvent.click(dialog().getByRole("button", { name: "Save areas" }))
    expect(await screen.findByRole("cell", { name: "Altinho (Panaji), Miramar (Panaji)" })).toBeVisible()
    expect(requests.find(({ method }) => method === "PUT")?.body).toEqual({ areaIds: [11, 12] })
  })
})
