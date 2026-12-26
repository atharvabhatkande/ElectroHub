import { expect, it } from "vitest"
import { findUnknownAreas } from "@/features/installations/locationMatch"

const panaji = { stateName: "Goa", districtName: "North Goa", cityName: "Panaji" }

it("finds areas of the provider that the service company does not know", () => {
  const own = [{ ...panaji, areaName: "Altinho" }, { ...panaji, cityName: "Mapusa", areaName: "Miramar" }]
  const provider = [{ ...panaji, areaName: "ALTINHO" }, { ...panaji, areaName: "Miramar" }, { ...panaji, cityName: "Mapusa", areaName: "Elsewhere" }]
  expect(findUnknownAreas(panaji, own, provider)).toEqual({ hasCity: true, unknownAreas: ["Miramar"] })
})

it("notices a district that is written differently", () => {
  expect(findUnknownAreas(panaji, [], [{ ...panaji, districtName: "Goa North", areaName: "Altinho" }])).toEqual({ hasCity: false, unknownAreas: [] })
})
