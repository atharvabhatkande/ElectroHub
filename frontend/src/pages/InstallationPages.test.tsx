import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf, TENANT_A } from "@/test/fakeBackend"

const dialog = () => within(screen.getByRole("dialog"))
const dialogClosed = () => waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument())
const providers = { "GET /platform/providers": { data: pageOf({ tenantId: TENANT_A, providerName: "Alpha Power" }) } }

describe("city head", () => {
  const goa = { stateId: 1, stateName: "Goa" }
  const technician = (staffId: number, fullName: string, enabled = true) => ({ staffId, fullName, email: `t${staffId}@example.com`, role: "TECHNICIAN", enabled })
  const job = { requestId: 70, customerMeterConnectionId: 2, customerEmail: "ravi@example.com", technicianId: 8, technicianName: "Tara", requestStatus: "ASSIGNED", assignedAt: "2026-12-20T10:00:00", completedAt: null }
  const meter = (customerMeterConnectionId: number) => ({ customerMeterConnectionId, customerArea: "Altinho", meterType: "Household" })

  function cityHeadBackend(changes: Parameters<typeof fakeBackend>[0] = {}) {
    return fakeBackend({
      ...loggedIn("CITY_HEAD"), ...providers,
      "GET /platform/city": {
        data: pageOf({
          ...goa,
          districtCityResponse: [{
            districtId: 2, districtName: "North Goa", districtHeadEmail: "d@example.com",
            cityResponse: [{ cityId: 3, cityName: "Panaji", cityHeadEmail: "asha@example.com" }, { cityId: 4, cityName: "Mapusa", cityHeadEmail: "other@example.com" }],
          }],
        }),
      },
      "GET /platform/area": { data: pageOf({ ...goa, districts: [{ districtId: 2, districtName: "North Goa", cities: [{ cityId: 3, cityName: "Panaji", areas: [{ areaId: 44, areaName: "Altinho", pincode: "403001" }] }] }] }) },
      "GET /platform/city-head/all": {
        data: pageOf({ customerName: "Asha", customerEmail: "c1@example.com", meters: [meter(1)] }, { customerName: "Ravi", customerEmail: "ravi@example.com", meters: [meter(2)] }),
      },
      "GET /platform/city-head/assigned": { data: pageOf(job) },
      "GET /platform/service-area/employee/TECHNICIAN/area/44": {
        data: pageOf({ employeeId: 7, employeeName: "t7@example.com" }, { employeeId: 8, employeeName: "t8@example.com" }, { employeeId: 9, employeeName: "t9@example.com" }),
      },
      "GET /platform/staff": { data: pageOf(technician(7, "Tom"), technician(8, "Tara"), technician(9, "Disabled Dan", false)) },
      ...changes,
    })
  }

  it("sends an active technician of the area", async () => {
    const requests = cityHeadBackend({ "POST /platform/city-head/assign/technician": { data: { message: "ok" } } })
    openApp("/installations")
    await userEvent.click(await screen.findByRole("button", { name: "Send technician for c1@example.com" }))
    await dialog().findByRole("option", { name: "Tom (t7@example.com)" })
    expect(dialog().getAllByRole("option").map((option) => option.textContent)).toEqual(["Please choose", "Tom (t7@example.com)", "Tara (t8@example.com)"])
    await userEvent.selectOptions(dialog().getByLabelText("Technician"), "Tom (t7@example.com)")
    await userEvent.click(dialog().getByRole("button", { name: "Send technician" }))
    await dialogClosed()
    expect(requests.find(({ method, url }) => method === "POST" && url.startsWith("/platform/city-head"))?.body)
      .toEqual({ tenantId: TENANT_A, customerEmail: "c1@example.com", customerMeterConnectionId: 1, technicianId: 7 })
    expect(requests.filter(({ url }) => url === "/platform/city-head/assigned").length).toBeGreaterThan(1)
    expect(requests.find(({ url }) => url === "/platform/city-head/all")?.params).toMatchObject({ cityName: "Panaji", connectionStatus: "PENDING", pageNo: 0 })
  })

  it("replaces a technician, without offering the present one", async () => {
    const requests = cityHeadBackend({ "PATCH /platform/city-head/assign/technician": { data: { message: "ok" } } })
    openApp("/installations")
    expect(within(await screen.findByRole("row", { name: /Ravi/ })).getByText("Assigned")).toBeVisible()
    await userEvent.click(screen.getByRole("button", { name: "Change technician for ravi@example.com" }))
    await dialog().findByRole("option", { name: "Tom (t7@example.com)" })
    expect(dialog().queryByRole("option", { name: "Tara (t8@example.com)" })).not.toBeInTheDocument()
    await userEvent.selectOptions(dialog().getByLabelText("Technician"), "Tom (t7@example.com)")
    await userEvent.click(dialog().getByRole("button", { name: "Change technician" }))
    await dialogClosed()
    expect(requests.find(({ method }) => method === "PATCH")?.body).toMatchObject({ customerMeterConnectionId: 2, technicianId: 7 })
  })

  it("asks again if an earlier city head has already sent somebody", async () => {
    const requests = cityHeadBackend({
      "GET /platform/city-head/assigned": { data: pageOf() },
      "POST /platform/city-head/assign/technician": { status: 409, message: "Exists" },
      "PATCH /platform/city-head/assign/technician": { data: { message: "ok" } },
    })
    openApp("/installations")
    await userEvent.click(await screen.findByRole("button", { name: "Send technician for ravi@example.com" }))
    await userEvent.selectOptions(await dialog().findByLabelText("Technician"), await dialog().findByRole("option", { name: "Tom (t7@example.com)" }))
    await userEvent.click(dialog().getByRole("button", { name: "Send technician" }))
    expect(await dialog().findByText(/already sent a technician/)).toBeVisible()
    expect(requests.some(({ method }) => method === "PATCH")).toBe(false)
    await userEvent.click(dialog().getByRole("button", { name: "Change technician" }))
    await dialogClosed()
  })

  it("offers no change for installed meters", async () => {
    cityHeadBackend()
    openApp("/installations")
    await userEvent.selectOptions(await screen.findByLabelText("Status"), "Installed")
    await waitFor(() => expect(screen.queryByRole("button", { name: /technician for/ })).not.toBeInTheDocument())
    expect(await screen.findByRole("button", { name: "Details of c1@example.com" })).toBeVisible()
  })
})

describe("technician", () => {
  const job = (meterConnectionRequestId: number, customerName: string, requestStatus: string) => ({
    meterConnectionRequestId, meterConnectionId: 1, requestStatus, customerName, customerEmail: "c@example.com", meterType: "Household",
    address: { addressId: null, state: "Goa", district: "North Goa", city: "Panaji", area: "Altinho", pincode: "403001", addressLine: "12 Hill Road", landMark: null },
  })

  it("installs a meter with an initial reading, and only once", async () => {
    let status = "ASSIGNED"
    const requests = fakeBackend({
      ...loggedIn("TECHNICIAN", { id: 8 }), ...providers,
      "GET /platform/technician/8": () => ({ data: pageOf(job(70, "Asha", status), job(60, "Ravi", "COMPLETED")) }),
      [`POST /platform/technician/install-meter/connection/70?tenantId=${TENANT_A}`]: () => {
        status = "COMPLETED"
        return { data: { message: "ok" } }
      },
    })
    openApp("/my-installations")
    expect(await screen.findByText("12 Hill Road, Altinho, Panaji, North Goa, Goa 403001")).toBeVisible()
    expect(screen.queryByText("Ravi")).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole("button", { name: "Install meter for Asha" }))
    for (const wrong of ["", "-5", "1.5"]) {
      await userEvent.clear(dialog().getByLabelText("Initial reading (kWh)"))
      if (wrong) await userEvent.type(dialog().getByLabelText("Initial reading (kWh)"), wrong)
      await userEvent.click(dialog().getByRole("button", { name: "Finish installation" }))
      expect(await dialog().findByText("Enter the whole number on the meter, 0 or more")).toBeVisible()
    }
    expect(requests.some(({ url }) => url.includes("install-meter"))).toBe(false)
    await userEvent.clear(dialog().getByLabelText("Initial reading (kWh)"))
    await userEvent.type(dialog().getByLabelText("Initial reading (kWh)"), "120{Enter}")
    expect(await screen.findByText("Nothing to install")).toBeVisible()
    expect(requests.find(({ url }) => url.includes("install-meter"))?.body).toEqual({ initialReading: 120 })
    await userEvent.selectOptions(screen.getByLabelText("Status"), "Completed")
    expect(screen.getByText("Asha")).toBeVisible()
    expect(screen.queryByRole("button", { name: /Install meter/ })).not.toBeInTheDocument()
  })
})
