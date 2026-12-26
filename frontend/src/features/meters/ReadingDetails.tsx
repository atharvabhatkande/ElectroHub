import { useCurrentUser } from "@/auth/AuthContext"
import { Detail, Details } from "@/components/Details"
import { formatDateTime, formatUnits } from "@/lib/format"
import type { MeterReadingResponseForBiller } from "@/types/api"

export function ReadingDetails({ reading }: { reading: MeterReadingResponseForBiller }) {
  const user = useCurrentUser()
  const { previousReading, currentReading, latitude, longitude } = reading
  return (
    <Details>
      <Detail label="Previous reading">{formatUnits(previousReading)}</Detail>
      <Detail label="Current reading">{formatUnits(currentReading)}</Detail>
      <Detail label="Read on">{formatDateTime(reading.readingDate)}</Detail>
      <Detail label="Read by">{reading.capturedBy === user.id ? "You" : "Another biller"}</Detail>
      <Detail label="Location">{latitude === null || longitude === null ? "Not saved" : `${latitude}, ${longitude}`}</Detail>
    </Details>
  )
}
