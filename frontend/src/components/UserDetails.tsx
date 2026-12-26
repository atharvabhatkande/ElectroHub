import { getRoleLabel, type CurrentUser } from "@/auth/roles"
import { Detail, Details } from "@/components/Details"
import { getLocationText } from "@/lib/format"

const HAS_LOCATIONS = ["STATE_HEAD", "DISTRICT_HEAD", "CITY_HEAD", "TECHNICIAN", "BILLER", "HIGHER_MANAGER", "MANAGER", "PERSONNEL"]

/** Used on the dashboard and on the profile page */
export function UserDetails({ user }: { user: CurrentUser }) {
  const locations = user.locations.map(getLocationText).join(", ")
  return (
    <Details>
      <Detail label="Name">{user.fullName ?? "Not entered yet"}</Detail>
      <Detail label="Email">{user.email}</Detail>
      <Detail label="Role">{getRoleLabel(user.role)}</Detail>
      {user.providerName && <Detail label="Provider">{user.providerName}</Detail>}
      {(locations || HAS_LOCATIONS.includes(user.role)) && (
        <Detail label="Assigned locations">{locations || "No location is assigned to you yet"}</Detail>
      )}
    </Details>
  )
}
