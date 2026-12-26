import { FilterSelect } from "@/components/Filters"
import { changePlace, getPlaceOptions, LEVEL_LABEL, type Level, type Place, type PlaceRow } from "@/features/places/places"

type PlaceFilterProps = { rows: PlaceRow[] | undefined; levels: readonly Level[]; value: Place; onChange: (place: Place) => void }

/** Dependent filters above a table. LocationFilter does the same for the service company, where each role sees other levels. */
export function PlaceFilter({ rows = [], levels, value, onChange }: PlaceFilterProps) {
  return levels.map((level) => {
    const options = getPlaceOptions(rows, value, level, levels)
    return (
      <FilterSelect
        key={level} label={LEVEL_LABEL[level]} value={value[`${level}Id`]} options={options ?? []} disabled={!options}
        onChange={(id) => onChange(changePlace(value, level, id))}
      />
    )
  })
}
