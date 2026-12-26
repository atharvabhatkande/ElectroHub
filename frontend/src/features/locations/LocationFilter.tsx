import { FilterSelect } from "@/components/Filters"
import { useCities, useDistricts, useLocationAccess, useStates } from "@/features/locations/useLocations"

/** IDs as text, because the value of a select box is always text */
export type LocationChoice = { stateId?: string; districtId?: string; cityId?: string }

type LocationFilterProps = { value: LocationChoice; onChange: (value: LocationChoice) => void; levels?: ("state" | "district" | "city")[] }

/**
 * State, district, city: each box offers only what belongs to the box before. Choosing another state removes the
 * chosen district and city, because they would not fit any more. A head sees only the boxes below the own level.
 */
export function LocationFilter({ value, onChange, levels = ["state", "district", "city"] }: LocationFilterProps) {
  const { seesStates, seesDistricts } = useLocationAccess()
  const withDistrict = seesDistricts && levels.includes("district")
  const withCity = levels.includes("city")
  const { stateId, districtId, cityId } = value
  const canChooseDistrict = !seesStates || !!stateId
  const canChooseCity = !seesDistricts || !!districtId

  const states = useStates()
  const districts = useDistricts(withDistrict && canChooseDistrict)
  const cities = useCities(withCity && canChooseCity)

  const districtsOfState = districts.data?.filter(({ state }) => !stateId || String(state.stateId) === stateId)
  const citiesOfDistrict = cities.data?.filter((city) => !districtId || String(city.districtId) === districtId)

  return (
    <>
      {seesStates && (
        <FilterSelect
          label="State" value={stateId ?? ""} options={(states.data ?? []).map((state) => ({ value: String(state.stateId), label: state.stateName }))}
          onChange={(id) => onChange({ stateId: id || undefined, districtId: undefined, cityId: undefined })}
        />
      )}
      {withDistrict && (
        <FilterSelect
          label="District" value={districtId ?? ""} disabled={!canChooseDistrict || !districtsOfState}
          options={(districtsOfState ?? []).map((district) => ({ value: String(district.districtId), label: district.districtName }))}
          onChange={(id) => onChange({ stateId, districtId: id || undefined, cityId: undefined })}
        />
      )}
      {withCity && (
        <FilterSelect
          label="City" value={cityId ?? ""} disabled={!canChooseCity || !citiesOfDistrict}
          options={(citiesOfDistrict ?? []).map((city) => ({ value: String(city.cityId), label: city.cityName }))}
          onChange={(id) => onChange({ stateId, districtId, cityId: id || undefined })}
        />
      )}
    </>
  )
}

/** Does a row fit the choice? For lists that are already loaded. */
export function isInLocation(row: { stateId: number; districtId?: number; cityId?: number }, choice: LocationChoice) {
  return (
    (!choice.stateId || String(row.stateId) === choice.stateId) &&
    (!choice.districtId || String(row.districtId) === choice.districtId) &&
    (!choice.cityId || String(row.cityId) === choice.cityId)
  )
}
