import { expect, it } from "vitest"
import { getInvitableRoles, isMoreSenior } from "@/auth/roles"

it("only higher roles are more senior, and never across the two sides", () => {
  expect(isMoreSenior("MANAGEMENT", "SALES")).toBe(true)
  expect(isMoreSenior("MANAGEMENT", "MANAGEMENT")).toBe(false)
  expect(isMoreSenior("SALES", "MANAGEMENT")).toBe(false)
  expect(isMoreSenior("OPERATIONAL_HEAD", "POC")).toBe(false)
  expect(isMoreSenior("SUPER_ADMIN", "PERSONNEL")).toBe(false)
})

it("offers only roles that the backend accepts", () => {
  expect(getInvitableRoles("SALES")).toEqual(["STATE_HEAD", "DISTRICT_HEAD", "CITY_HEAD", "CRM_AGENT", "TECHNICIAN", "BILLER", "CUSTOMER", "POC"])
  expect(getInvitableRoles("CITY_HEAD")).toEqual(["CRM_AGENT", "TECHNICIAN", "BILLER", "CUSTOMER"])
  expect(getInvitableRoles("CRM_AGENT")).toEqual(["CUSTOMER"])
  expect(getInvitableRoles("OPERATIONAL_HEAD")).toEqual(["HIGHER_MANAGER", "MANAGER", "PERSONNEL"])
})
