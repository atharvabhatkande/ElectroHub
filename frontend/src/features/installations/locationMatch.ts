type CityNames = { stateName: string; districtName: string; cityName: string }
type AreaNames = CityNames & { areaName: string }

/** Like LocationHelper in the backend: all names must be equal, capital letters do not matter */
function isSameCity(a: CityNames, b: CityNames) {
  const getText = ({ stateName, districtName, cityName }: CityNames) => [stateName, districtName, cityName].join("/").toLowerCase()
  return getText(a) === getText(b)
}

/** Areas of the provider in this city that the service company does not know */
export function findUnknownAreas(city: CityNames, ownAreas: AreaNames[], providerAreas: AreaNames[]) {
  const ownNames = ownAreas.filter((area) => isSameCity(area, city)).map((area) => area.areaName.toLowerCase())
  const inCity = providerAreas.filter((area) => isSameCity(area, city))
  return {
    hasCity: inCity.length > 0,
    unknownAreas: inCity.map((area) => area.areaName).filter((name) => !ownNames.includes(name.toLowerCase())),
  }
}
