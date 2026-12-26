import { expect, it } from "vitest"
import { changePlace, getPlaceOptions, LEVELS, NO_PLACE, type PlaceRow } from "@/features/places/places"

const rows: PlaceRow[] = [
  { stateId: 1, stateName: "Maharashtra", districtId: 1, districtName: "Pune", cityId: 1, cityName: "Pune", areaId: 1, areaName: "Kothrud" },
  { stateId: 1, stateName: "Maharashtra", districtId: 1, districtName: "Pune", cityId: 1, cityName: "Pune", areaId: 2, areaName: "Aundh" },
  { stateId: 2, stateName: "Goa", districtId: 5, districtName: "North Goa", cityId: 9, cityName: "Panaji", areaId: 3, areaName: "Altinho" },
]
const labels = (place: typeof NO_PLACE, level: (typeof LEVELS)[number]) => getPlaceOptions(rows, place, level, LEVELS)?.map((option) => option.label)

it("offers only places inside the chosen larger place", () => {
  const goa = { ...NO_PLACE, stateId: "2" }
  expect(labels(NO_PLACE, "state")).toEqual(["Goa", "Maharashtra"])
  expect(labels(goa, "district")).toEqual(["North Goa"])
  expect(labels(goa, "city")).toBeUndefined()
  expect(labels({ stateId: "1", districtId: "1", cityId: "1", areaId: "" }, "area")).toEqual(["Aundh", "Kothrud"])
})

it("shows the district if two cities could have the same name", () => {
  expect(getPlaceOptions(rows, NO_PLACE, "city", ["city", "area"])?.map((option) => option.label)).toEqual(["Panaji (North Goa)", "Pune (Pune)"])
})

it("removes smaller places when a larger one changes", () => {
  const place = { stateId: "1", districtId: "1", cityId: "1", areaId: "2" }
  expect(changePlace(place, "state", "2")).toEqual({ stateId: "2", districtId: "", cityId: "", areaId: "" })
  expect(changePlace(place, "city", "7")).toEqual({ stateId: "1", districtId: "1", cityId: "7", areaId: "" })
})
