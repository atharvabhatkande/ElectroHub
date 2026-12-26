import { useCurrentUser } from "@/auth/AuthContext"
import { MANAGEMENT_ROLES } from "@/auth/roles"
import { useAllPages } from "@/hooks/useApiQuery"
import type { DistrictResponse, StateDistrictCityAreaResponse, StateDistrictCityResponse, StateDistrictCityServiceAreaResponse, StateResponse } from "@/types/api"

// The backend decides which locations a person sees: Management all, a head only the own ones.
// Cities and areas arrive as a tree (state > districts > cities). A table needs rows, so flatMap makes a flat list of them.

/** A district head may not ask for states, and a city head neither for states nor for districts: the backend answers 403 */
export function useLocationAccess() {
  const { role } = useCurrentUser()
  const seesStates = MANAGEMENT_ROLES.includes(role) || role === "STATE_HEAD"
  return { seesStates, seesDistricts: seesStates || role === "DISTRICT_HEAD" }
}

/** After a change of a location or its head, these lists may be different */
export const LOCATION_URLS = ["/platform/state", "/platform/district", "/platform/city", "/platform/area", "/platform/service-area", "/platform/staff", "/platform/invite"]

export function useStates(isEnabled = true) {
  const { seesStates } = useLocationAccess()
  return useAllPages<StateResponse>("/platform/state", { name: "name", sortDirection: "asc" }, isEnabled && seesStates)
}

export function useDistricts(isEnabled = true) {
  const { seesDistricts } = useLocationAccess()
  return useAllPages<DistrictResponse>("/platform/district", { name: "name", sortDirection: "asc" }, isEnabled && seesDistricts)
}

export function useCities(isEnabled = true) {
  const query = useAllPages<StateDistrictCityResponse>("/platform/city", { name: "name", sortDirection: "asc" }, isEnabled)
  const cities = query.data?.flatMap(({ stateId, stateName, districtCityResponse }) =>
    districtCityResponse.flatMap(({ cityResponse, ...district }) => cityResponse.map((city) => ({ ...city, ...district, stateId, stateName }))),
  )
  return { ...query, data: cities }
}
export type City = NonNullable<ReturnType<typeof useCities>["data"]>[number]

export function useAreas(isEnabled = true) {
  const query = useAllPages<StateDistrictCityAreaResponse>("/platform/area", { name: "name", sortDirection: "asc" }, isEnabled)
  const areas = query.data?.flatMap(({ stateId, stateName, districts }) =>
    districts.flatMap(({ districtId, districtName, cities }) =>
      cities.flatMap(({ cityId, cityName, areas }) =>
        areas.map(({ areaId, areaName, pincode }) => ({ areaId, areaName, pincode, cityId, cityName, districtId, districtName, stateId, stateName })),
      ),
    ),
  )
  return { ...query, data: areas }
}
export type Area = NonNullable<ReturnType<typeof useAreas>["data"]>[number]

export function useServiceAreas() {
  const query = useAllPages<StateDistrictCityServiceAreaResponse>("/platform/service-area", { name: "id", sortDirection: "desc" })
  const serviceAreas = query.data?.flatMap(({ stateId, stateName, districts }) =>
    districts.flatMap(({ districtId, districtName, cities }) =>
      cities.flatMap(({ cityId, cityName, serviceAreas }) =>
        serviceAreas.map((serviceArea) => ({ ...serviceArea, cityId, cityName, districtId, districtName, stateId, stateName })),
      ),
    ),
  )
  return { ...query, data: serviceAreas }
}
export type ServiceArea = NonNullable<ReturnType<typeof useServiceAreas>["data"]>[number]
