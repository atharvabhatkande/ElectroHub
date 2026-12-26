import { EmptyState } from "@/components/States"
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select"
import type { useBillerArea } from "@/features/meters/useBillerArea"

/** Select box for the own service areas of a biller */
export function AreaChoice({ choice }: { choice: ReturnType<typeof useBillerArea> }) {
  const { areaNames, areaName, chooseArea } = choice
  if (!areaName) {
    return <EmptyState title="No service area is assigned to you yet" text="A city head assigns areas to billers. Reload this page after that." />
  }
  return (
    <div className="mb-4">
      <NativeSelect aria-label="Service area" value={areaName} onChange={(event) => chooseArea(event.target.value)}>
        {areaNames.map((name) => <NativeSelectOption key={name} value={name}>{name}</NativeSelectOption>)}
      </NativeSelect>
    </div>
  )
}
