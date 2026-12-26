import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it } from "vitest"
import type { Role } from "@/auth/roles"
import { getComplaintActions } from "@/features/complaints/complaintRules"
import type { ComplaintResponse } from "@/types/api"
import { EMPTY_PAGE, fakeBackend, loggedIn, openApp, pageOf, TENANT_A } from "@/test/fakeBackend"

const dialog = () => within(screen.getByRole("dialog"))
const dialogClosed = () => waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument())
const providers = { "GET /platform/providers": { data: pageOf({ tenantId: TENANT_A, providerName: "Alpha Power" }) } }
const complaint = {
  complaintId: 5, customerId: 3, customerName: "Atharva", meterNo: "E9B105CEF7", area: "Altinho", description: "No power since morning", status: "PENDING", handlerRole: "PERSONNEL",
  technicianId: null, technicianName: null, createdAt: "2026-12-20T10:00:00", resolvedAt: null, resolutionNote: null,
} as unknown as ComplaintResponse
const address = { addressId: 1, state: "Goa", district: "North Goa", city: "Panaji", area: "Altinho", pincode: "403001", addressLine: "12 Hill Road", landMark: null }

describe("customer", () => {
  it("reports a problem with an installed meter", async () => {
    let rows: unknown[] = []
    const requests = fakeBackend({
      ...loggedIn("CUSTOMER"), ...providers,
      "GET /platform/customer/meters": { data: pageOf({ customerMeterId: 3, meterNo: "E9B105CEF7", meterType: "Household", customerArea: "Altinho" }) },
      "GET /platform/customer/complaints": () => ({ data: pageOf(...rows) }),
      [`POST /platform/customer/complaints?tenantId=${TENANT_A}`]: () => {
        rows = [complaint]
        return { status: 201, data: { id: 5, message: "ok" } }
      },
    })
    openApp("/customer/complaints")
    await waitFor(() => expect(screen.getByRole("button", { name: "Report a problem" })).toBeEnabled())
    await userEvent.click(screen.getByRole("button", { name: "Report a problem" }))
    await userEvent.click(dialog().getByRole("button", { name: "Send complaint" }))
    expect(await dialog().findByText("Cannot be empty")).toBeVisible()
    await userEvent.type(dialog().getByLabelText("What is the problem?"), "No power since morning")
    await userEvent.click(dialog().getByRole("button", { name: "Send complaint" }))
    await dialogClosed()
    expect(await screen.findByText("No power since morning")).toBeVisible()
    expect(requests.find(({ method, url }) => method === "POST" && url.includes("complaints"))?.body).toEqual({ customerMeterId: 3, description: "No power since morning" })
  })

  it("explains that a complaint needs an installed meter", async () => {
    fakeBackend({ ...loggedIn("CUSTOMER"), ...providers, "GET /platform/customer/meters": { data: pageOf() }, "GET /platform/customer/complaints": { data: EMPTY_PAGE } })
    openApp("/customer/complaints")
    expect(await screen.findByText(/A complaint always belongs to an installed meter/)).toBeVisible()
    expect(screen.getByRole("button", { name: "Report a problem" })).toBeDisabled()
  })

  it("shows the answer of the provider, and the message for a complaint of somebody else", async () => {
    fakeBackend({
      ...loggedIn("CUSTOMER"), ...providers, "GET /platform/customer/complaints/6": { status: 403, message: "Access Denied" },
      "GET /platform/customer/complaints/5": { data: { ...complaint, status: "RESOLVED", technicianName: "Prajwal", resolvedAt: "2026-12-21T10:00:00", resolutionNote: "Fuse changed" } },
    })
    const { unmount } = openApp(`/customer/complaints?provider=${TENANT_A}&complaint=5`)
    expect(await screen.findByText("Fuse changed")).toBeVisible()
    expect(screen.getByText("The complaint is closed.")).toBeVisible()
    unmount()
    openApp(`/customer/complaints?provider=${TENANT_A}&complaint=6`)
    expect(await screen.findByText("Access Denied")).toBeVisible()
  })
})

describe("provider staff", () => {
  const altinho = { locations: [{ type: "AREA" as const, id: 1, name: "Altinho" }] }

  /** The answers change like in the real backend */
  function complaintBackend(role: string, first: Partial<ComplaintResponse>) {
    let current = { ...complaint, ...first }
    const change = (changes: Partial<ComplaintResponse>) => () => {
      current = { ...current, ...changes }
      return { data: { message: "ok" } }
    }
    return fakeBackend({
      ...loggedIn(role, altinho),
      "GET /tenant/complaint": () => ({ data: pageOf(current) }),
      "GET /tenant/complaint/5": () => ({
        data: {
          complaint: current, customerMobileNo: "9876543210", address,
          assignments: current.technicianId ? [{ technicianId: 7, technicianName: "Prajwal", technicianEmail: "prajwalgawade@electrohub.com", assignedBy: "pe@electrohub.com", assignedAt: "2026-12-20T11:00:00", completedAt: null, note: "Fuse ordered" }] : [],
        },
      }),
      "GET /tenant/complaint/5/technicians": { data: [{ technicianId: 7, fullName: "Prajwal", email: "prajwalgawade@electrohub.com" }, { technicianId: 8, fullName: "Siddhi", email: "siddhijaiswal@electrohub.com" }] },
      "POST /tenant/complaint/5/assign": change({ status: "ASSIGNED", technicianId: 7, technicianName: "Prajwal" }),
      "PATCH /tenant/complaint/5/escalate": change({ status: "ESCALATED", handlerRole: "MANAGER" }),
      "PATCH /tenant/complaint/5/resolve": change({ status: "RESOLVED", resolutionNote: "Customer confirmed" }),
    })
  }

  it("sends a technician and shows the new status", async () => {
    const requests = complaintBackend("PERSONNEL", {})
    openApp("/provider/complaints")
    await userEvent.click(await screen.findByRole("button", { name: "Open complaint 5" }))
    await userEvent.click(await screen.findByRole("button", { name: "Send technician" }))
    await userEvent.selectOptions(dialog().getByLabelText("Technician"), await dialog().findByRole("option", { name: "Prajwal (prajwalgawade@electrohub.com)" }))
    await userEvent.click(dialog().getByRole("button", { name: "Send technician" }))
    await dialogClosed()
    expect(requests.find(({ url }) => url.endsWith("/assign"))?.body).toEqual({ technicianId: 7 })
    expect(await screen.findByText("Assigned")).toBeVisible()
    expect(screen.getByText("Fuse ordered")).toBeVisible()
    expect(screen.queryByRole("button", { name: "Escalate" })).not.toBeInTheDocument()
    expect(screen.queryByRole("button", { name: "Resolve" })).not.toBeInTheDocument()
  })

  it("does not offer the present technician again while the work is open", async () => {
    complaintBackend("PERSONNEL", { status: "IN_PROGRESS", technicianId: 7, technicianName: "Prajwal" })
    openApp("/provider/complaints?complaint=5")
    await userEvent.click(await screen.findByRole("button", { name: "Change technician" }))
    await dialog().findByRole("option", { name: "Siddhi (siddhijaiswal@electrohub.com)" })
    expect(dialog().getAllByRole("option")).toHaveLength(2)
  })

  it("escalates after a question. Then the lower level can only read", async () => {
    const requests = complaintBackend("PERSONNEL", {})
    openApp("/provider/complaints?complaint=5")
    await userEvent.click(await screen.findByRole("button", { name: "Escalate" }))
    expect(requests.some(({ method, url }) => method === "PATCH" && url.includes("complaint"))).toBe(false)
    await userEvent.click(within(screen.getByRole("alertdialog")).getByRole("button", { name: "Escalate" }))
    expect(await screen.findByText(/This complaint was handed to a manager/)).toBeVisible()
    expect(screen.queryByRole("button", { name: /technician|Escalate|Resolve/ })).not.toBeInTheDocument()
  })

  it("closes a fixed complaint only with a note", async () => {
    const requests = complaintBackend("POC", { status: "FIXED", technicianId: 7, technicianName: "Prajwal" })
    openApp("/provider/complaints?complaint=5")
    await userEvent.click(await screen.findByRole("button", { name: "Resolve" }))
    await userEvent.click(dialog().getByRole("button", { name: "Resolve" }))
    expect(await dialog().findByText("Cannot be empty")).toBeVisible()
    await userEvent.type(dialog().getByLabelText("Closing note"), "Customer confirmed")
    await userEvent.click(dialog().getByRole("button", { name: "Resolve" }))
    await dialogClosed()
    expect(requests.find(({ url }) => url.endsWith("/resolve"))?.body).toEqual({ resolutionNote: "Customer confirmed" })
    expect(await screen.findByText("Customer confirmed")).toBeVisible()
    expect(screen.queryByRole("button", { name: /technician|Escalate|Resolve/ })).not.toBeInTheDocument()
  })

  it.each<[Role, Partial<ComplaintResponse>, string]>([
    ["PERSONNEL", { status: "PENDING" }, "assign escalate"],
    ["PERSONNEL", { status: "ASSIGNED" }, "assign"],
    ["PERSONNEL", { status: "FIXED" }, "assign escalate resolve"],
    ["PERSONNEL", { status: "ESCALATED", handlerRole: "MANAGER" }, ""],
    ["MANAGER", { status: "ESCALATED", handlerRole: "MANAGER" }, "assign"],
    ["MANAGER", { status: "FIXED", handlerRole: "HIGHER_MANAGER" }, ""],
    ["HIGHER_MANAGER", { status: "FIXED", handlerRole: "HIGHER_MANAGER" }, "assign resolve"],
    ["POC", { status: "FIXED", handlerRole: "MANAGER" }, "assign escalate resolve"],
    ["POC", { status: "RESOLVED" }, ""],
  ])("%s with %o may: %s", (role, changes, allowed) => {
    const { canAssign, canEscalate, canResolve } = getComplaintActions({ ...complaint, ...changes }, role)
    expect([canAssign && "assign", canEscalate && "escalate", canResolve && "resolve"].filter(Boolean).join(" ")).toBe(allowed)
  })

  it("asks for nothing if the person has no areas", async () => {
    const requests = fakeBackend(loggedIn("PERSONNEL"))
    openApp("/provider/complaints")
    expect(await screen.findByText("No areas are assigned to you yet")).toBeVisible()
    expect(requests.some(({ url }) => url === "/tenant/complaint")).toBe(false)
  })

  it("shows the message for a complaint of another area", async () => {
    fakeBackend({ ...loggedIn("PERSONNEL", altinho), "GET /tenant/complaint/9": { status: 403, message: "Access Denied" } })
    openApp("/provider/complaints?complaint=9")
    expect(await screen.findByText("Access Denied")).toBeVisible()
  })
})

describe("technician", () => {
  it("starts the work and reports it as fixed, but cannot close the complaint", async () => {
    let status = "ASSIGNED"
    const requests = fakeBackend({
      ...loggedIn("TECHNICIAN"), ...providers,
      "GET /platform/technician/complaints": () => ({
        data: pageOf({ complaintId: 5, description: "No power", status, customerName: "Atharva", customerMobileNo: "9876543210", meterNo: "E9B105CEF7", address }),
      }),
      [`PATCH /platform/technician/complaints/5?tenantId=${TENANT_A}`]: ({ body }) => {
        status = (body as { status: string }).status
        return { data: { message: "ok" } }
      },
    })
    openApp("/my-complaints")
    await userEvent.click(await screen.findByRole("button", { name: "Start work for Atharva" }))
    expect(await screen.findByText("In progress")).toBeVisible()
    expect(screen.queryByRole("button", { name: /Start work/ })).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole("button", { name: "Report the problem of Atharva as fixed" }))
    await userEvent.type(dialog().getByLabelText("What did you do?"), "Changed the fuse")
    await userEvent.click(dialog().getByRole("button", { name: "Report as fixed" }))
    await dialogClosed()
    expect(await screen.findByText("Nothing to fix")).toBeVisible()
    expect(requests.filter(({ method }) => method === "PATCH").map(({ body }) => body)).toEqual([{ status: "IN_PROGRESS" }, { status: "FIXED", note: "Changed the fuse" }])
    await userEvent.selectOptions(screen.getByLabelText("Work"), "Finished or handed over")
    expect(screen.getByText("Fixed")).toBeVisible()
    expect(screen.queryByRole("button", { name: /Resolve/ })).not.toBeInTheDocument()
  })
})
