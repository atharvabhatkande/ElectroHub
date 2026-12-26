import { useSearchParams } from "react-router"
import { useCurrentUser } from "@/auth/AuthContext"

/**
 * The backend shows meters and bills for one service area at a time, by its name. The own areas come with the login.
 * Like the provider, the choice is in the address (?provider=...&area=Kothrud). The first area is chosen automatically.
 */
export function useBillerArea() {
  const { locations } = useCurrentUser()
  const [searchParams, setSearchParams] = useSearchParams()
  // Two cities can have an area with the same name. The backend then answers with the meters of both.
  const areaNames = [...new Set(locations.map((location) => location.name))].sort()
  const areaName = areaNames.find((name) => name === searchParams.get("area")) ?? areaNames.at(0)
  function chooseArea(area: string) {
    // Without a provider in the address, the only provider was chosen automatically, and stays chosen
    const provider = searchParams.get("provider")
    setSearchParams(provider ? { provider, area } : { area })
  }
  return { areaNames, areaName, chooseArea }
}
