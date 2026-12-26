import type { FieldErrors } from "react-hook-form"
import { OptionsField } from "@/components/FormFields"
import { changePlace, getPlaceOptions, LEVEL_LABEL, type Level, type Place, type PlaceRow } from "@/features/places/places"

type PlaceFieldsProps = {
  /** undefined while loading */
  rows: PlaceRow[] | undefined
  loadError?: unknown
  levels: readonly Level[]
  value: Place
  onChange: (place: Place) => void
  errors?: FieldErrors<Place>
}

/** Dependent select boxes in a form: the state decides about the districts, the district about the cities, the city about the areas */
export function PlaceFields({ rows, loadError, levels, value, onChange, errors }: PlaceFieldsProps) {
  return levels.map((level) => {
    const options = rows && getPlaceOptions(rows, value, level, levels)
    const isWaiting = !!rows && !options
    return (
      <OptionsField
        key={level} label={LEVEL_LABEL[level]} value={value[`${level}Id`]} error={errors?.[`${level}Id`]?.message} loadError={loadError}
        options={isWaiting ? [] : options} disabled={isWaiting} emptyText={isWaiting ? "Choose the field above first." : "Nothing was added here yet."}
        onChange={(event) => onChange(changePlace(value, level, event.target.value))}
      />
    )
  })
}
