import type { LocationResponse } from "@/types/api"

const money = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR" })

/** 1290.5 becomes "₹1,290.50". Only for showing. The frontend never calculates with money. */
export function formatMoney(amount: number) {
  return money.format(amount)
}

const rate = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 4 })

/** Price of one unit. A rate may have 4 decimals: "₹8.5525/kWh" */
export function formatRate(ratePerUnit: number) {
  return `${rate.format(ratePerUnit)}/kWh`
}

export function formatDate(date: string) {
  return new Date(date).toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" })
}

export function formatDateTime(date: string) {
  return new Date(date).toLocaleString("en-GB", { day: "numeric", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" })
}

/** "2026-12" becomes "December 2026". Some old readings have no month. */
export function formatMonth(month: string | null) {
  return month ? new Date(`${month}-01T00:00:00`).toLocaleDateString("en-GB", { month: "long", year: "numeric" }) : "Unknown"
}

/** The present month and the ones before, as the backend writes them: ["2026-12", "2026-11", ...] */
export function getLastMonths(count: number, today = new Date()) {
  return Array.from({ length: count }, (_, index) => {
    const month = new Date(today.getFullYear(), today.getMonth() - index, 1)
    return `${month.getFullYear()}-${String(month.getMonth() + 1).padStart(2, "0")}`
  })
}

const number = new Intl.NumberFormat("en-IN")

/** Numbers on a meter and used units: "1,23,456 kWh" */
export function formatUnits(units: number | null) {
  return units === null ? "Unknown" : `${number.format(units)} kWh`
}

/** For a search in a list that is already loaded: is the text in one of the values? */
export function containsText(text: string, ...values: (string | null | undefined)[]) {
  return values.some((value) => value?.toLowerCase().includes(text.toLowerCase()))
}

/** "Pune (city)" */
export function getLocationText({ name, type }: LocationResponse) {
  return `${name} (${type.toLowerCase()})`
}
