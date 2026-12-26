/** The levels of a location, from large to small */
export const LEVELS = ["state", "district", "city", "area"] as const
export type Level = (typeof LEVELS)[number]

/** One row of a location list of a provider. A list of cities has no area, a list of districts also no city. */
export type PlaceRow = {
  stateId: number
  stateName: string
  districtId?: number
  districtName?: string
  cityId?: number
  cityName?: string
  areaId?: number
  areaName?: string
  pincode?: string
}

/** What is chosen in the select boxes. "" means nothing. */
export type Place = { stateId: string; districtId: string; cityId: string; areaId: string }
export const NO_PLACE: Place = { stateId: "", districtId: "", cityId: "", areaId: "" }

export const LEVEL_LABEL: Record<Level, string> = { state: "State", district: "District", city: "City", area: "Area" }

/** Another choice removes the choices of all smaller levels, because they do not belong to it */
export function changePlace(place: Place, level: Level, id: string): Place {
  const changed = { ...place, [`${level}Id`]: id }
  LEVELS.slice(LEVELS.indexOf(level) + 1).forEach((smaller) => (changed[`${smaller}Id`] = ""))
  return changed
}

/**
 * The options of one select box: only places inside the chosen larger places. "levels" are the visible boxes.
 * Returns undefined if the box before is still empty.
 */
export function getPlaceOptions(rows: PlaceRow[], place: Place, level: Level, levels: readonly Level[]) {
  const larger = levels.slice(0, levels.indexOf(level))
  if (larger.some((other) => !place[`${other}Id`])) return undefined

  const options = new Map<string, string>()
  rows
    .filter((row) => larger.every((other) => String(row[`${other}Id`]) === place[`${other}Id`]))
    .forEach((row) => {
      const name = row[`${level}Name`]
      // The same city name can exist in two districts
      const needsDistrict = level === "city" && !levels.includes("district")
      if (name) options.set(String(row[`${level}Id`]), needsDistrict ? `${name} (${row.districtName})` : name)
    })
  return [...options]
    .map(([value, label]) => ({ value, label }))
    .sort((a, b) => a.label.localeCompare(b.label))
}
