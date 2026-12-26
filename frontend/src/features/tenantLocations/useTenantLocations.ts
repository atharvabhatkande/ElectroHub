import type { Level, PlaceRow } from "@/features/places/places"
import { useAllLists } from "@/hooks/useApiQuery"
import type { TenantStateDistrictCityAreaResponse, TenantStateDistrictCityResponse, TenantStateDistrictResponse, TenantStateResponse } from "@/types/api"

// The locations of the own provider. The backend sends trees, and these functions make table rows out of them.

function toDistrictRows(states: TenantStateDistrictResponse[]): PlaceRow[] {
  return states.flatMap(({ districts, ...state }) => districts.map((district) => ({ ...state, ...district })))
}

function toCityRows(states: TenantStateDistrictCityResponse[]): PlaceRow[] {
  return states.flatMap(({ districts, ...state }) =>
    districts.flatMap(({ cities, ...district }) => cities.map((city) => ({ ...state, ...district, ...city }))),
  )
}

function toAreaRows(states: TenantStateDistrictCityAreaResponse[]): PlaceRow[] {
  return states.flatMap(({ districts, ...state }) =>
    districts.flatMap(({ cities, ...district }) =>
      cities.flatMap(({ areas, ...city }) => areas.map((area) => ({ ...state, ...district, ...city, ...area }))),
    ),
  )
}

export function useTenantStates(isEnabled = true) {
  return useAllLists<TenantStateResponse, PlaceRow>("/tenant/state/page/{page}", (states) => states, isEnabled)
}
export function useTenantDistricts(isEnabled = true) {
  return useAllLists("/tenant/district/page/{page}", toDistrictRows, isEnabled)
}
export function useTenantCities(isEnabled = true) {
  return useAllLists("/tenant/city/page/{page}", toCityRows, isEnabled)
}
export function useTenantAreas(isEnabled = true) {
  return useAllLists("/tenant/area/page/{page}", toAreaRows, isEnabled)
}

/** The list of one level. The other three queries wait, so they send nothing. */
export function useTenantPlaces(level: Level) {
  const states = useTenantStates(level === "state")
  const districts = useTenantDistricts(level === "district")
  const cities = useTenantCities(level === "city")
  const areas = useTenantAreas(level === "area")
  return { state: states, district: districts, city: cities, area: areas }[level]
}
