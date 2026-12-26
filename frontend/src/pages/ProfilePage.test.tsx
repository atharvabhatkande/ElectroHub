import { screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { expect, it } from "vitest"
import { createUser, fakeBackend, openApp, storeSession, TOKENS } from "@/test/fakeBackend"

const session = {
  "POST /platform/auth/refresh": { data: { accessToken: TOKENS.accessToken } },
  "GET /platform/me": { data: createUser("CITY_HEAD", { locations: [{ type: "CITY", id: 1, name: "Pune" }] }) },
}

it("shows the account and saves a new name", async () => {
  storeSession("platform")
  const requests = fakeBackend({ ...session, "PATCH /platform/me": { data: createUser("CITY_HEAD", { fullName: "Atharva Bhatkande" }) } })
  openApp("/profile")
  expect(await screen.findByText("Pune (city)")).toBeVisible()
  const input = screen.getByLabelText("Full name")
  await userEvent.clear(input)
  await userEvent.type(input, "Atharva Bhatkande")
  await userEvent.click(screen.getByRole("button", { name: "Save name" }))
  expect(await screen.findByText("Your name was saved")).toBeVisible()
  expect(screen.getAllByText("Atharva Bhatkande").length).toBeGreaterThan(1) // also in the top bar
  expect(requests.at(-1)?.body).toEqual({ fullName: "Atharva Bhatkande" })
})

it("refuses a wrong name and keeps the old one if saving fails", async () => {
  storeSession("platform")
  const requests = fakeBackend({ ...session, "PATCH /platform/me": { status: 500, message: "Something failed" } })
  openApp("/profile")
  const input = await screen.findByLabelText("Full name")
  await userEvent.clear(input)
  await userEvent.type(input, "7")
  await userEvent.click(screen.getByRole("button", { name: "Save name" }))
  expect(await screen.findByText(/Use 2 to 100 letters/)).toBeVisible()
  expect(requests.some((request) => request.method === "PATCH")).toBe(false)
  await userEvent.clear(input)
  await userEvent.type(input, "Atharva Bhatkande")
  await userEvent.click(screen.getByRole("button", { name: "Save name" }))
  expect(await screen.findByText("Something failed")).toBeVisible()
  expect(screen.getAllByText("Atharva Bhatkande").length).toBeGreaterThan(0)
})
