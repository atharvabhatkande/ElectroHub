import { Message } from "@/components/Message"
import { PageHeader } from "@/components/PageHeader"
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs"
import { LEVELS, type Level } from "@/features/places/places"
import { TenantLocationTab } from "@/features/tenantLocations/TenantLocationTab"

const TAB_LABEL: Record<Level, string> = { state: "States", district: "Districts", city: "Cities", area: "Areas" }

/** Where the own provider delivers electricity */
export default function TenantLocationsPage() {
  return (
    <>
      <PageHeader title="Locations" description="Where your organisation delivers electricity" />
      <div className="mb-4">
        <Message type="info">
          Technicians and billers of the service company are found by the names of state, district, city and area. All four must be written as the service company writes them.
        </Message>
      </div>
      <Tabs defaultValue="state">
        <TabsList className="mb-3">
          {LEVELS.map((level) => <TabsTrigger key={level} value={level}>{TAB_LABEL[level]}</TabsTrigger>)}
        </TabsList>
        {LEVELS.map((level) => <TabsContent key={level} value={level}><TenantLocationTab level={level} /></TabsContent>)}
      </Tabs>
    </>
  )
}
