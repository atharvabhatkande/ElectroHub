import { useAllPages } from "@/hooks/useApiQuery"
import type { CustomerMeterResponseForBill, MeterReadingResponseForBiller } from "@/types/api"

/** Installed meters of one provider in one area of the biller. The backend cannot search them, so the browser does. */
export function useMeters(tenantId: string, areaName: string) {
  return useAllPages<CustomerMeterResponseForBill>("/platform/biller", { tenantId, areaName })
}

export function getReadingsUrl(meterNo: string) {
  return `/platform/biller/meter/${encodeURIComponent(meterNo)}/readings`
}

/** All readings of a meter, the newest first. There is one per month, so the list stays short. */
export function useReadings(tenantId: string, meterNo: string) {
  return useAllPages<MeterReadingResponseForBiller>(getReadingsUrl(meterNo), { tenantId, name: "id", sortDirection: "desc" })
}
