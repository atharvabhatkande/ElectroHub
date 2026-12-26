import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf, TENANT_A, TENANT_B } from "@/test/fakeBackend"
import { getLastMonths } from "@/lib/format"

const THIS_MONTH = getLastMonths(1)[0]
const METER = "E9B105CEF7"
const dialog = () => within(screen.getByRole("dialog"))
const dialogClosed = () => waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument())

const address = { addressId: 1, state: "Goa", district: "North Goa", city: "Panaji", area: "Altinho", pincode: "403001", addressLine: "12 Hill Road", landMark: null }
const createMeter = (customerMeterNo: string, customerName: string, changes = {}) => ({
  customerName, customerEmail: "c@electrohub.com", address,
  meter: { customerMeterNo, meterType: "Household", meterStatus: "ACTIVE", initialReading: 100, installationDate: "2026-11-20T10:00:00", ratePerUnit: 8.55, fixedCharge: 50, photosRequired: 1, photosInterval: 0, ...changes },
})
const createReading = (meterReadingId: number, billingMonth: string, previousReading: number, currentReading: number, billed: boolean) => ({
  meterReadingId, meterNo: METER, customerName: "Atharva", customerEmail: "c@electrohub.com", previousReading, currentReading, billingMonth,
  readingDate: `${billingMonth}-02T10:00:00`, capturedBy: 1, latitude: null, longitude: null, billed,
})
const readingsUrl = `GET /platform/biller/meter/${METER}/readings`
const photosUrl = "/platform/biller/meter/readings/7/photos"

function billerBackend(changes: Parameters<typeof fakeBackend>[0] = {}) {
  return fakeBackend({
    ...loggedIn("BILLER", { locations: [{ type: "AREA", id: 1, name: "Altinho" }, { type: "AREA", id: 2, name: "Miramar" }] }),
    "GET /platform/providers": { data: pageOf({ tenantId: TENANT_A, providerName: "Alpha Power" }) },
    "GET /platform/biller": { data: pageOf(createMeter(METER, "Atharva"), createMeter("AAAA000000", "Deep")) },
    [readingsUrl]: { data: pageOf() },
    [`GET ${photosUrl}`]: { data: [] },
    ...changes,
  })
}
const openMeter = () => openApp(`/meters?provider=${TENANT_A}&area=Altinho&meter=${METER}`)

beforeEach(() => {
  // jsdom has no addresses for files
  URL.createObjectURL = vi.fn(() => "blob:photo")
  URL.revokeObjectURL = vi.fn()
})

describe("meter list", () => {
  it("lists the meters of an own area and searches in them", async () => {
    const requests = billerBackend()
    openApp("/meters")
    expect(await screen.findByText("Deep")).toBeVisible()
    await userEvent.type(screen.getByLabelText("Search meter, customer or address"), "e9b1")
    await waitFor(() => expect(screen.queryByText("Deep")).not.toBeInTheDocument())
    expect(screen.getByText(METER)).toBeVisible()
    await userEvent.selectOptions(screen.getByLabelText("Service area"), "Miramar")
    await waitFor(() => expect(requests.filter(({ url }) => url === "/platform/biller").map(({ params }) => [params.tenantId, params.areaName])).toEqual([[TENANT_A, "Altinho"], [TENANT_A, "Miramar"]]))
  })

  it("never shows meters of one provider for another one", async () => {
    billerBackend({
      "GET /platform/providers": { data: pageOf({ tenantId: TENANT_A, providerName: "Alpha" }, { tenantId: TENANT_B, providerName: "Beta" }) },
      "GET /platform/biller": ({ params }) => (params.tenantId === TENANT_A ? { data: pageOf(createMeter(METER, "Atharva")) } : new Promise(() => {})), // B never answers
    })
    openApp(`/meters?provider=${TENANT_A}`)
    expect(await screen.findByText("Atharva")).toBeVisible()
    await userEvent.selectOptions(screen.getByLabelText("Provider"), "Beta")
    await waitFor(() => expect(screen.queryByText("Atharva")).not.toBeInTheDocument())
  })

  it("explains what to do without a service area", async () => {
    const requests = billerBackend(loggedIn("BILLER"))
    openApp("/meters")
    expect(await screen.findByText("No service area is assigned to you yet")).toBeVisible()
    expect(requests.some(({ url }) => url === "/platform/biller")).toBe(false)
  })

  it("shows the message if the backend refuses a meter of another area", async () => {
    billerBackend({ [readingsUrl]: { status: 404, message: "Area Not found" } })
    openMeter()
    expect(await screen.findByText("Area Not found")).toBeVisible()
  })
})

describe("readings", () => {
  const field = () => dialog().getByLabelText("Number on the meter (kWh)")

  it("refuses wrong numbers and saves without a location, only once", async () => {
    let readings: unknown[] = []
    const requests = billerBackend({
      [readingsUrl]: () => ({ data: pageOf(...readings) }),
      [`POST /platform/biller/meter/generate-reading?tenantId=${TENANT_A}`]: async () => {
        await new Promise((resolve) => setTimeout(resolve, 50))
        readings = [createReading(7, THIS_MONTH, 100, 223, false)]
        return { status: 201, data: { id: 7, message: "ok" } }
      },
    })
    openMeter()
    await userEvent.click(await screen.findByRole("button", { name: "Enter reading" }))
    for (const [text, message] of [["-5", /Enter the whole number/], ["1.5", /Enter the whole number/], ["99", /Cannot be lower than the previous reading, 100/]] as const) {
      await userEvent.clear(field())
      await userEvent.type(field(), text)
      await userEvent.click(dialog().getByRole("button", { name: "Save reading" }))
      expect(await dialog().findByText(message)).toBeVisible()
    }
    await userEvent.clear(field())
    await userEvent.type(field(), "223")
    await userEvent.dblClick(dialog().getByRole("button", { name: "Save reading" }))
    await dialogClosed()
    expect(requests.filter(({ method, url }) => method === "POST" && url.includes("generate-reading")).map(({ body }) => body)).toEqual([{ meterNo: METER, currentReading: 223 }])
    // The history was loaded again, and a second reading in this month is not offered
    expect(await screen.findByText(/This month's reading is saved/)).toBeVisible()
    expect(screen.queryByRole("button", { name: "Enter reading" })).not.toBeInTheDocument()
  })

  it("checks the coordinates and sends both", async () => {
    const requests = billerBackend({ [`POST /platform/biller/meter/generate-reading?tenantId=${TENANT_A}`]: { data: { id: 7, message: "ok" } } })
    openMeter()
    await userEvent.click(await screen.findByRole("button", { name: "Enter reading" }))
    await userEvent.type(field(), "100")
    await userEvent.type(dialog().getByLabelText("Latitude"), "91")
    await userEvent.type(dialog().getByLabelText("Longitude"), "-181")
    await userEvent.click(dialog().getByRole("button", { name: "Save reading" }))
    expect(await dialog().findByText("Enter a number from -90 to 90")).toBeVisible()
    expect(dialog().getByText("Enter a number from -180 to 180")).toBeVisible()
    await userEvent.clear(dialog().getByLabelText("Latitude"))
    await userEvent.type(dialog().getByLabelText("Latitude"), "15.49")
    await userEvent.clear(dialog().getByLabelText("Longitude"))
    await userEvent.click(dialog().getByRole("button", { name: "Save reading" }))
    expect(await dialog().findByText("Enter both numbers, or leave both empty")).toBeVisible()
    await userEvent.type(dialog().getByLabelText("Longitude"), "73.82")
    await userEvent.click(dialog().getByRole("button", { name: "Save reading" }))
    await dialogClosed()
    expect(requests.find(({ method, url }) => method === "POST" && url.includes("generate-reading"))?.body).toEqual({ meterNo: METER, currentReading: 100, latitude: 15.49, longitude: 73.82 })
  })

  it("asks the browser for the location only after a click, and accepts a refusal", async () => {
    const getCurrentPosition = vi.fn((_: unknown, onError: (error: unknown) => void) => onError({ code: 1, PERMISSION_DENIED: 1 }))
    vi.stubGlobal("navigator", Object.assign(Object.create(navigator), { geolocation: { getCurrentPosition } }))
    try {
      billerBackend()
      openMeter()
      await userEvent.click(await screen.findByRole("button", { name: "Enter reading" }))
      expect(getCurrentPosition).not.toHaveBeenCalled()
      await userEvent.click(dialog().getByRole("button", { name: "Use my location" }))
      expect(await dialog().findByText(/The browser may not use your location/)).toBeVisible()
      getCurrentPosition.mockImplementation(((onSuccess: (position: unknown) => void) => onSuccess({ coords: { latitude: 15.12345678, longitude: 73.5 } })) as never)
      await userEvent.click(dialog().getByRole("button", { name: "Use my location" }))
      await waitFor(() => expect(dialog().getByLabelText("Latitude")).toHaveValue("15.123457"))
      expect(dialog().getByLabelText("Longitude")).toHaveValue("73.5")
    } finally {
      vi.unstubAllGlobals()
    }
  })

  it("shows the message for a second reading in one month", async () => {
    billerBackend({ [`POST /platform/biller/meter/generate-reading?tenantId=${TENANT_A}`]: { status: 409, message: "This meter already has a reading for this month" } })
    openMeter()
    await userEvent.click(await screen.findByRole("button", { name: "Enter reading" }))
    await userEvent.type(field(), "200{Enter}")
    expect(await dialog().findByText("This meter already has a reading for this month")).toBeVisible()
  })

  it("corrects only the latest reading without a bill", async () => {
    const requests = billerBackend({
      [readingsUrl]: { data: pageOf(createReading(7, "2026-10", 150, 900, false), createReading(6, "2026-09", 120, 150, false), createReading(5, "2026-08", 100, 120, true)) },
      "GET /platform/biller/meter/readings/6/photos": { data: [] },
      [`PATCH /platform/biller/meter/readings/7?tenantId=${TENANT_A}`]: { data: { message: "ok" } },
    })
    openMeter()
    await userEvent.click(await screen.findByRole("button", { name: "Correct reading" })) // findBy fails if there are two
    expect(field()).toHaveValue("900")
    expect(dialog().queryByLabelText("Latitude")).not.toBeInTheDocument()
    await userEvent.clear(field())
    await userEvent.type(field(), "190{Enter}")
    await dialogClosed()
    expect(requests.find(({ method }) => method === "PATCH")?.body).toEqual({ currentReading: 190 })
  })
})

describe("photos and bill", () => {
  const openReading = { [readingsUrl]: { data: pageOf(createReading(7, THIS_MONTH, 100, 223, false)) } }
  const photo = new File(["photo"], "meter.jpg", { type: "image/jpeg" })
  const uploadUrl = `POST ${photosUrl}?tenantId=${TENANT_A}`

  it("sends a photo as multipart, keeps it after an error, and shows the saved one with the token", async () => {
    let answers = [{ status: 409, message: "Seconds needed between two photos: 5" }, { status: 201, data: { id: 31, message: "ok" } }]
    const photos: unknown[] = []
    const requests = billerBackend({
      ...openReading,
      [`GET ${photosUrl}`]: () => ({ data: [...photos] }),
      [uploadUrl]: () => {
        const [answer, ...others] = answers
        answers = others
        if (answer.status === 201) photos.push({ photoId: 31, capturedAt: "2026-12-02T10:01:00" })
        return answer
      },
      "GET /platform/biller/meter/photos/31": {},
    })
    const { container } = openMeter()
    expect(await screen.findByText(/This meter type needs 1/)).toBeVisible()
    expect(screen.getByText("1 more photo is needed for the bill")).toBeVisible()
    expect(screen.getByRole("button", { name: "Create bill" })).toBeDisabled()

    await userEvent.upload(screen.getByLabelText(/Take or choose a photo/), photo)
    await userEvent.click(screen.getByRole("button", { name: "Upload" }))
    expect(await screen.findByText("Seconds needed between two photos: 5")).toBeVisible()
    await userEvent.click(screen.getByRole("button", { name: "Upload" })) // the photo is still there
    await waitFor(() => expect(screen.getByRole("button", { name: "Create bill" })).toBeEnabled())

    const uploads = requests.filter(({ method, url }) => method === "POST" && url.startsWith(photosUrl))
    expect(uploads).toHaveLength(2)
    expect((uploads[1].body as FormData).get("photo")).toBeInstanceOf(File)
    expect(requests.some(({ url }) => url.includes("generate-reading"))).toBe(false)
    const download = requests.find(({ url }) => url === "/platform/biller/meter/photos/31")
    expect(download).toMatchObject({ params: { tenantId: TENANT_A }, token: "Bearer access-1" })
    expect(container.innerHTML).not.toContain("access-1")
  })

  it("releases the memory of a photo when the page closes", async () => {
    billerBackend({ ...openReading, [`GET ${photosUrl}`]: { data: [{ photoId: 31, capturedAt: "2026-12-02T10:01:00" }] }, "GET /platform/biller/meter/photos/31": { data: "file" } })
    const { unmount } = openMeter()
    await waitFor(() => expect(screen.getByAltText("Photo 1 of the meter")).toHaveAttribute("src", "blob:photo"))
    unmount()
    expect(URL.revokeObjectURL).toHaveBeenCalledWith("blob:photo")
  })

  it("refuses other files and files above 5 MB", async () => {
    const requests = billerBackend(openReading)
    openMeter()
    const input = await screen.findByLabelText(/Take or choose a photo/)
    await userEvent.setup({ applyAccept: false }).upload(input, new File(["x"], "a.gif", { type: "image/gif" }))
    expect(await screen.findByText("Choose a JPEG or PNG image.")).toBeVisible()
    const large = new File(["x"], "a.png", { type: "image/png" })
    Object.defineProperty(large, "size", { value: 5 * 1024 * 1024 + 1 })
    await userEvent.upload(input, large)
    expect(await screen.findByText("The photo is larger than 5 MB.")).toBeVisible()
    expect(requests.some(({ url }) => url.startsWith(photosUrl + "?"))).toBe(false)
  })

  it("waits between two photos", async () => {
    billerBackend({
      ...openReading, "GET /platform/biller": { data: pageOf(createMeter(METER, "Atharva", { photosRequired: 2, photosInterval: 30 })) }, [uploadUrl]: { status: 201, data: { id: 31, message: "ok" } },
    })
    openMeter()
    const input = await screen.findByLabelText(/Take or choose a photo/)
    await userEvent.upload(input, photo)
    await userEvent.click(screen.getByRole("button", { name: "Upload" }))
    await waitFor(() => expect(screen.queryByAltText("Chosen photo")).not.toBeInTheDocument())
    await userEvent.upload(input, photo)
    expect(screen.getByRole("button", { name: /Upload in \d+ s/ })).toBeDisabled()
  })

  it("creates one bill and shows the amounts of the backend", async () => {
    const requests = billerBackend({
      ...openReading, "GET /platform/biller": { data: pageOf(createMeter(METER, "Atharva", { photosRequired: 0 })) },
      [`POST /platform/biller/meter/generate-bill?tenantId=${TENANT_A}`]: { status: 201, data: { id: 12, message: "Bill generated, but the email to the customer could not be sent" } },
      "GET /platform/biller/bills/12": {
        data: {
          billId: 12, billNumber: "5315817DB5", customerName: "Atharva", customerEmail: "c@electrohub.com", meterNumber: METER, meterType: "Household", billingMonth: THIS_MONTH,
          previousReading: 100, currentReading: 223, unitsConsumed: 123, ratePerUnit: 8.55, amount: 1051.65, taxPercent: 18, tax: 189.3, fixedCharge: 50, totalAmount: 1290.95,
          billStatus: "PENDING", generatedAt: "2026-12-26T12:08:52", dueDate: "2027-01-26T12:08:52",
        },
      },
    })
    openMeter()
    await userEvent.click(await screen.findByRole("button", { name: "Create bill" }))
    const question = within(screen.getByRole("alertdialog"))
    expect(question.getByText(/from 100 kWh to 223 kWh/)).toBeVisible()
    await userEvent.dblClick(question.getByRole("button", { name: "Create bill" }))
    expect((await screen.findAllByText("₹1,290.95"))[0]).toBeVisible()
    expect(screen.getByText("Bill generated, but the email to the customer could not be sent")).toBeVisible()
    expect(requests.filter(({ url }) => url.includes("generate-bill")).map(({ body }) => body)).toEqual([{ meterNo: METER, meterReadingId: 7 }])
    expect(requests.filter(({ url }) => url.endsWith("/readings")).length).toBeGreaterThan(1)
  })

  it("shows why the backend refuses a bill, and a missing rate before that", async () => {
    billerBackend({
      ...openReading, "GET /platform/biller": { data: pageOf(createMeter(METER, "Atharva", { photosRequired: 0 })) },
      [`POST /platform/biller/meter/generate-bill?tenantId=${TENANT_A}`]: { status: 409, message: "Meter Bill Already Exists" },
    })
    const { unmount } = openMeter()
    await userEvent.click(await screen.findByRole("button", { name: "Create bill" }))
    await userEvent.click(within(screen.getByRole("alertdialog")).getByRole("button", { name: "Create bill" }))
    expect(await screen.findByText("Meter Bill Already Exists")).toBeVisible()
    unmount()
    billerBackend({ ...openReading, "GET /platform/biller": { data: pageOf(createMeter(METER, "Atharva", { photosRequired: 0, ratePerUnit: null })) } })
    openMeter()
    expect(await screen.findByText(/The provider has not set the rate/)).toBeVisible()
    expect(screen.getByRole("button", { name: "Create bill" })).toBeDisabled()
  })
})
