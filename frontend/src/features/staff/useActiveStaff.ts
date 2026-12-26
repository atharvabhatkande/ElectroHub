import type { Role } from "@/auth/roles"
import type { Option } from "@/components/FormFields"
import { useAllPages } from "@/hooks/useApiQuery"
import type { StaffResponse } from "@/types/api"

/** People who can be chosen for a job. The backend refuses disabled accounts. */
export function useActiveStaff(role: Role, isEnabled = true) {
  const query = useAllPages<StaffResponse>("/platform/staff", { role, name: "username", sortDirection: "asc" }, isEnabled)
  return { ...query, data: query.data?.filter((person) => person.enabled) }
}

export function toStaffOptions(staff: StaffResponse[] | undefined): Option[] | undefined {
  return staff?.map(({ email, fullName }) => ({ value: email, label: fullName ? `${fullName} (${email})` : email }))
}
