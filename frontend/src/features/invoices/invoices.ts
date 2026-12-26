import type { AllTenantBillingResponse, TenantBillingResponse, TenantBillResponse } from "@/types/api"

export type Invoice = TenantBillResponse & { providerName: string }

export const ALL_INVOICES_URL = "/platform/tenant-billing/page/{page}"

/** All invoices are grouped by provider, the invoices of one provider are not. This makes the same table rows out of both. */
export function toInvoices(entries: (AllTenantBillingResponse | TenantBillingResponse)[]): Invoice[] {
  return entries.flatMap((entry) =>
    "bills" in entry
      ? entry.bills.map((bill) => ({ ...bill, providerName: entry.providerName }))
      : [{ ...entry, providerName: entry.tenant.providerName }],
  )
}
