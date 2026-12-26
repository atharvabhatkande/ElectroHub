import { Printer } from "lucide-react"
import type { ReactNode } from "react"
import { PageHeader } from "@/components/PageHeader"
import { ErrorState } from "@/components/States"
import { Button } from "@/components/ui/button"
import { Skeleton } from "@/components/ui/skeleton"
import type { BillUrl } from "@/features/bills/BillList"
import { BillView } from "@/features/bills/BillView"
import { useApiQuery } from "@/hooks/useApiQuery"
import type { CustomerMeterBillResponse } from "@/types/api"

type BillPageProps = {
  url: BillUrl
  billId: string
  /** Not needed for provider staff: the backend takes the provider from the token */
  tenantId?: string
  providerName: string
  onBack: () => void
  /** More buttons, for example to send the bill again */
  actions?: ReactNode
  children?: ReactNode
}

/** Loads one bill and shows it. The three portals use different addresses, but the same answer and the same view. */
export function BillPage({ url, billId, tenantId, providerName, onBack, actions, children }: BillPageProps) {
  const { data: bill, error, refetch } = useApiQuery<CustomerMeterBillResponse>(`${url}/${encodeURIComponent(billId)}`, { tenantId })
  return (
    <>
      <div className="print:hidden">
        <PageHeader
          title="Electricity bill"
          actions={<><Button variant="outline" onClick={onBack}>All bills</Button>{bill && !error && <>{actions}<Button variant="outline" onClick={() => window.print()}><Printer />Print</Button></>}</>}
        />
        {children}
      </div>
      {error ? <ErrorState error={error} onRetry={() => void refetch()} /> : bill ? <BillView bill={bill} providerName={providerName} /> : <Skeleton className="h-96 max-w-3xl" />}
    </>
  )
}
