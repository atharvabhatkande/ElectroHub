import { screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { expect, it } from "vitest"
import { fakeBackend, loggedIn, openApp, pageOf, TENANT_A, TENANT_B } from "@/test/fakeBackend"

const provider = (tenantId: string, providerName: string, active = true) => ({ tenantId, providerName, schemaName: "internal", invitedBy: "s@electrohub.com", active })
const invitation = (invitationId: number, email: string, status: string) => ({
  invitationId, email, status, role: "MANAGER", expireAt: "2026-12-26T10:00:00Z", invitedBy: "atharvabhatkande@electrohub.com",
})
const dialog = () => within(screen.getByRole("dialog"))

it("invites a contact person only together with an active provider", async () => {
  const requests = fakeBackend({
    ...loggedIn("SALES"),
    "GET /platform/invite": { data: pageOf() },
    "GET /platform/tenant/page/0": { data: pageOf(provider(TENANT_A, "Alpha Power"), provider(TENANT_B, "Old Power", false)) },
    "POST /platform/invite": { data: {} },
  })
  openApp("/invitations")
  await userEvent.click(await screen.findByRole("button", { name: "Invite somebody" }))
  expect(dialog().queryByRole("option", { name: "Management" })).not.toBeInTheDocument()
  await userEvent.selectOptions(dialog().getByLabelText("Role"), "POC")
  await userEvent.type(dialog().getByLabelText("Email"), "poc@electrohub.com")
  await userEvent.click(dialog().getByRole("button", { name: "Send invitation" }))
  expect(await dialog().findByText("Please choose", { selector: "p" })).toBeVisible()
  expect(requests.some(({ method, url }) => method === "POST" && url === "/platform/invite")).toBe(false)

  expect(dialog().queryByRole("option", { name: /Old Power/ })).not.toBeInTheDocument()
  await userEvent.selectOptions(dialog().getByLabelText("Provider"), "Alpha Power")
  await userEvent.click(dialog().getByRole("button", { name: "Send invitation" }))
  await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument())
  expect(requests.find(({ method, url }) => method === "POST" && url === "/platform/invite")?.body).toEqual({ email: "poc@electrohub.com", role: "POC", tenantId: TENANT_A })
})

it("invites provider staff without sending a provider, and loads the list again", async () => {
  const rows = [invitation(1, "old@electrohub.com", "EXPIRED")]
  const requests = fakeBackend({
    ...loggedIn("OPERATIONAL_HEAD"),
    "GET /tenant/invite": () => ({ data: pageOf(...rows) }),
    "POST /tenant/invite": () => {
      rows.push(invitation(2, "new@electrohub.com", "PENDING"))
      return { data: {} }
    },
  })
  openApp("/provider/invitations")
  await userEvent.click(await screen.findByRole("button", { name: "Invite somebody" }))
  expect(dialog().getAllByRole("option").map((option) => option.textContent)).toEqual(["Please choose", "Higher manager", "Manager", "Personnel"])
  await userEvent.selectOptions(dialog().getByLabelText("Role"), "MANAGER")
  await userEvent.type(dialog().getByLabelText("Email"), "new@electrohub.com{Enter}")
  expect(await screen.findByRole("cell", { name: "new@electrohub.com" })).toBeVisible()
  expect(requests.find(({ method, url }) => method === "POST" && url === "/tenant/invite")?.body).toEqual({ email: "new@electrohub.com", role: "MANAGER" })

  await userEvent.selectOptions(screen.getByLabelText("Status"), "EXPIRED")
  expect(screen.getByText("old@electrohub.com")).toBeVisible()
  expect(screen.queryByRole("cell", { name: "new@electrohub.com" })).not.toBeInTheDocument()
})

it("keeps the form open if the email is already registered", async () => {
  fakeBackend({ ...loggedIn("POC"), "GET /tenant/invite": { data: pageOf() }, "POST /tenant/invite": { status: 409, message: "User Already Exist" } })
  openApp("/provider/invitations")
  await userEvent.click(await screen.findByRole("button", { name: "Invite somebody" }))
  await userEvent.selectOptions(dialog().getByLabelText("Role"), "MANAGER")
  await userEvent.type(dialog().getByLabelText("Email"), "used@electrohub.com{Enter}")
  expect(await dialog().findByText("There is already an account with this email.")).toBeVisible()
})
