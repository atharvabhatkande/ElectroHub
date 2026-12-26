import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { expect, it } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf } from "@/test/fakeBackend"

const goa = { stateId: 1, stateName: "Goa", stateHeadEmail: "atharvabhatkande@electrohub.com" }
const kerala = { stateId: 2, stateName: "Kerala", stateHeadEmail: "other@electrohub.com" }
const dialog = () => within(screen.getByRole("dialog"))

it("adds a state and shows it in the list", async () => {
  const states = [kerala]
  const requests = fakeBackend({
    ...loggedIn("MANAGEMENT"),
    "GET /platform/state": () => ({ data: pageOf(...states) }),
    "POST /platform/state": () => {
      states.push(goa)
      return { data: { message: "ok" } }
    },
  })
  openApp("/locations")
  await userEvent.click(await screen.findByRole("button", { name: "Add state" }))
  await userEvent.click(dialog().getByRole("button", { name: "Add" }))
  expect(await dialog().findByText("Enter a name")).toBeVisible()
  await userEvent.type(dialog().getByLabelText("Name"), "Goa")
  await userEvent.type(dialog().getByLabelText("Email of the state head"), "head@electrohub.com{Enter}")
  expect(await screen.findByRole("cell", { name: "Goa" })).toBeVisible()
  expect(requests.find(({ method, url }) => method === "POST" && url === "/platform/state")?.body).toEqual({ name: "Goa", stateHeadEmail: "head@electrohub.com" })
})

it("shows a duplicate as a message in the form", async () => {
  fakeBackend({ ...loggedIn("MANAGEMENT"), "GET /platform/state": { data: pageOf(goa) }, "POST /platform/state": { status: 409, message: "Exists" } })
  openApp("/locations")
  await userEvent.click(await screen.findByRole("button", { name: "Add state" }))
  await userEvent.type(dialog().getByLabelText("Name"), "Goa")
  await userEvent.type(dialog().getByLabelText("Email of the state head"), "head@electrohub.com{Enter}")
  expect(await dialog().findByText("There is already a state with this name.")).toBeVisible()
})

it("lets a state head add districts only to the own state", async () => {
  const requests = fakeBackend({
    ...loggedIn("STATE_HEAD"),
    "GET /platform/state": { data: pageOf(goa, kerala) },
    "GET /platform/district": { data: pageOf({ districtId: 9, districtName: "Idukki", districtHeadEmail: "d@electrohub.com", state: kerala }) },
    "POST /platform/district": { data: { message: "ok" } },
  })
  openApp("/locations")
  expect(await screen.findByRole("cell", { name: "Goa" })).toBeVisible()
  expect(screen.queryByRole("button", { name: "Add state" })).not.toBeInTheDocument()
  await userEvent.click(screen.getByRole("tab", { name: "Districts" }))
  expect(await screen.findByRole("cell", { name: "Idukki" })).toBeVisible()
  expect(screen.queryByRole("button", { name: "Change head of Idukki" })).not.toBeInTheDocument()
  await userEvent.click(screen.getByRole("button", { name: "Add district" }))
  expect(dialog().getAllByRole("option").map((option) => option.textContent)).toEqual(["Please choose", "Goa"])
  await userEvent.type(dialog().getByLabelText("Name"), "North Goa")
  await userEvent.type(dialog().getByLabelText("Email of the district head"), "north@electrohub.com{Enter}")
  await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument())
  expect(requests.find(({ method, url }) => method === "POST" && url === "/platform/district")?.body)
    .toEqual({ stateId: 1, districtName: "North Goa", districtHeadEmail: "north@electrohub.com" })
})

it("changes the service area form with the city and the kind of work", async () => {
  const city = (cityId: number, cityName: string) => ({ cityId, cityName, cityHeadEmail: "atharvabhatkande@electrohub.com" })
  const area = (areaId: number, areaName: string) => ({ areaId, areaName, pincode: "403001", city: null })
  const inState = (key: string, content: object) => ({ stateId: 1, stateName: "Goa", [key]: [content] })
  const requests = fakeBackend({
    ...loggedIn("CITY_HEAD"),
    "GET /platform/service-area": { data: pageOf() },
    "GET /platform/city": {
      data: pageOf(inState("districtCityResponse", { districtId: 5, districtName: "North Goa", districtHeadEmail: "d@electrohub.com", cityResponse: [city(1, "Panaji"), city(2, "Mapusa")] })),
    },
    "GET /platform/area": {
      data: pageOf(inState("districts", {
        districtId: 5, districtName: "North Goa",
        cities: [{ cityId: 1, cityName: "Panaji", areas: [area(11, "Altinho")] }, { cityId: 2, cityName: "Mapusa", areas: [area(22, "Duler")] }],
      })),
    },
    "GET /platform/staff": ({ params }) => ({
      data: pageOf(
        { staffId: 1, fullName: "Active", email: `${params.role}@electrohub.com`, role: params.role, enabled: true },
        { staffId: 2, fullName: "Disabled", email: "gone@electrohub.com", role: params.role, enabled: false },
      ),
    }),
    "POST /platform/service-area": { data: { message: "ok" } },
  })
  openApp("/service-areas")
  await userEvent.click(await screen.findByRole("button", { name: "Add service area" }))
  await userEvent.selectOptions(dialog().getByLabelText("City"), "Panaji, North Goa")
  await dialog().findByRole("option", { name: "Altinho (403001)" })
  await userEvent.selectOptions(dialog().getByLabelText("Area"), "11")
  await userEvent.selectOptions(dialog().getByLabelText("City"), "Mapusa, North Goa")
  expect(dialog().getByLabelText("Area")).toHaveValue("")
  expect(dialog().queryByRole("option", { name: "Altinho (403001)" })).not.toBeInTheDocument()
  await userEvent.selectOptions(dialog().getByLabelText("Area"), "22")
  await userEvent.selectOptions(dialog().getByLabelText("Work"), "BILLER")
  await userEvent.selectOptions(dialog().getByLabelText("Person"), await dialog().findByRole("option", { name: /BILLER@/ }))
  expect(dialog().queryByRole("option", { name: /gone@/ })).not.toBeInTheDocument()
  await userEvent.click(dialog().getByRole("button", { name: "Add" }))
  await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument())
  expect(requests.find(({ method, url }) => method === "POST" && url === "/platform/service-area")?.body)
    .toEqual({ areaId: 22, serviceType: "BILLER", employeeEmail: "BILLER@electrohub.com" })
})
