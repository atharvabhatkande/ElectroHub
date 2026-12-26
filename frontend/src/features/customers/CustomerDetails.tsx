import type { ReactNode } from "react"
import { Detail, Details } from "@/components/Details"
import { StatusBadge } from "@/components/StatusBadge"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import type { CustomerAddressResponse, CustomerDetailsResponse } from "@/types/api"

export function getAddressText({ addressLine, landMark, area, city, district, state, pincode }: CustomerAddressResponse) {
  return [addressLine, landMark, area, city, district, `${state} ${pincode}`].filter(Boolean).join(", ")
}

type CustomerDetailsProps = {
  customer: CustomerDetailsResponse
  /** What to show for an address without a meter connection, for example a button */
  renderNoConnection?: (address: CustomerAddressResponse) => ReactNode
}

/** Contact, addresses and meters. Used by the service company, by the city head and, read only, by the provider. */
export function CustomerDetails({ customer, renderNoConnection }: CustomerDetailsProps) {
  return (
    <div className="space-y-4">
      <Card>
        <CardHeader><CardTitle>Contact</CardTitle></CardHeader>
        <CardContent>
          <Details>
            <Detail label="Name">{customer.customerName}</Detail>
            <Detail label="Email">{customer.customerEmail}</Detail>
            <Detail label="Mobile">{customer.mobileNo}</Detail>
            <Detail label="Status"><StatusBadge status={customer.active ? "ACTIVE" : "INACTIVE"} /></Detail>
          </Details>
        </CardContent>
      </Card>
      {customer.addresses.map((address) => {
        // The backend allows one connection for each address
        const connection = customer.connections.find((other) => other.addressId === address.addressId)
        return (
          <Card key={address.addressId}>
            <CardHeader><CardTitle>Address and meter</CardTitle></CardHeader>
            <CardContent className="space-y-5">
              <p className="text-sm">{getAddressText(address)}</p>
              {connection ? (
                <Details>
                  <Detail label="Connection"><StatusBadge status={connection.connectionStatus} /></Detail>
                  <Detail label="Meter type">{connection.meterType}</Detail>
                  <Detail label="Meter number">{connection.meterNo ?? "Given when the meter is installed"}</Detail>
                </Details>
              ) : (
                renderNoConnection?.(address) ?? <p className="text-muted-foreground text-sm">No meter was requested yet.</p>
              )}
            </CardContent>
          </Card>
        )
      })}
    </div>
  )
}
