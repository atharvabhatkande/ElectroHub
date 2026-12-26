import { PageHeader } from "@/components/PageHeader"
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs"
import { AreasTab } from "@/features/locations/AreasTab"
import { CitiesTab } from "@/features/locations/CitiesTab"
import { DistrictsTab } from "@/features/locations/DistrictsTab"
import { StatesTab } from "@/features/locations/StatesTab"
import { useLocationAccess } from "@/features/locations/useLocations"

/** Every head starts with the own level: a city head sees only cities and areas */
export default function LocationsPage() {
  const { seesStates, seesDistricts } = useLocationAccess()
  return (
    <>
      <PageHeader title="Locations" description="States, districts, cities and areas of the service company, and who is responsible for them" />
      <Tabs defaultValue={seesStates ? "states" : seesDistricts ? "districts" : "cities"}>
        <TabsList className="mb-3">
          {seesStates && <TabsTrigger value="states">States</TabsTrigger>}
          {seesDistricts && <TabsTrigger value="districts">Districts</TabsTrigger>}
          <TabsTrigger value="cities">Cities</TabsTrigger>
          <TabsTrigger value="areas">Areas</TabsTrigger>
        </TabsList>
        <TabsContent value="states"><StatesTab /></TabsContent>
        <TabsContent value="districts"><DistrictsTab /></TabsContent>
        <TabsContent value="cities"><CitiesTab /></TabsContent>
        <TabsContent value="areas"><AreasTab /></TabsContent>
      </Tabs>
    </>
  )
}
