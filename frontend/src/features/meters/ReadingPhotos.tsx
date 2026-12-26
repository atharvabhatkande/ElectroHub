import { useEffect, useState } from "react"
import { toast } from "sonner"
import { sendData } from "@/api/client"
import { Modal } from "@/components/Dialogs"
import { PhotoUpload } from "@/components/PhotoUpload"
import { ErrorState } from "@/components/States"
import { Skeleton } from "@/components/ui/skeleton"
import { PrivatePhoto } from "@/features/meters/PrivatePhoto"
import { useApiQuery } from "@/hooks/useApiQuery"
import { useSave } from "@/hooks/useSave"
import { formatDateTime } from "@/lib/format"
import type { MeterReadingPhotoResponse, MeterReadingResponseForBiller, MeterResponseForBill, SingleResponse } from "@/types/api"

function getPhotosUrl(readingId: number) {
  return `/platform/biller/meter/readings/${readingId}/photos`
}

export function usePhotos(readingId: number, tenantId: string) {
  return useApiQuery<MeterReadingPhotoResponse[]>(getPhotosUrl(readingId), { tenantId })
}

type ReadingPhotosProps = { reading: MeterReadingResponseForBiller; meter: MeterResponseForBill; tenantId: string }

/** Photos of one reading. New ones can be added until the reading has a bill. */
export function ReadingPhotos({ reading, meter, tenantId }: ReadingPhotosProps) {
  const { data: photos, error, refetch } = usePhotos(reading.meterReadingId, tenantId)
  const [opened, setOpened] = useState<MeterReadingPhotoResponse>()
  const [waitSeconds, setWaitSeconds] = useState(0)
  const upload = useSave((photo: File) => {
    const form = new FormData()
    form.append("photo", photo) // the backend expects the name "photo" and one file for each request
    return sendData<SingleResponse>("post", `${getPhotosUrl(reading.meterReadingId)}?tenantId=${tenantId}`, form)
  }, [getPhotosUrl(reading.meterReadingId)])

  useEffect(() => {
    if (waitSeconds === 0) return
    const timer = window.setTimeout(() => setWaitSeconds(waitSeconds - 1), 1000)
    return () => window.clearTimeout(timer)
  }, [waitSeconds])

  async function send(photo: File) {
    await upload.mutateAsync(photo)
    // Only a help for the user. The backend measures the time itself and refuses a photo that comes too early.
    setWaitSeconds(meter.photosInterval ?? 0)
    toast.success("The photo was saved")
  }

  if (error) return <ErrorState error={error} onRetry={() => void refetch()} />
  if (!photos) return <Skeleton className="h-24" />
  return (
    <div className="space-y-3">
      <p className="text-sm">
        {photos.length} {photos.length === 1 ? "photo" : "photos"} saved.{" "}
        {meter.photosRequired ? `This meter type needs ${meter.photosRequired}, with at least ${meter.photosInterval} seconds between two.` : "This meter type needs none."}
      </p>
      {photos.length > 0 && (
        <ul className="flex flex-wrap gap-3">
          {photos.map((photo, index) => (
            <li key={photo.photoId}>
              <button
                type="button" aria-label={`Enlarge photo ${index + 1}`} onClick={() => setOpened(photo)}
                className="focus-visible:ring-ring/50 block overflow-hidden rounded-md border outline-none focus-visible:ring-[3px]"
              >
                <PrivatePhoto photoId={photo.photoId} tenantId={tenantId} alt={`Photo ${index + 1} of the meter`} className="size-24 object-cover" />
              </button>
            </li>
          ))}
        </ul>
      )}
      {!reading.billed && <PhotoUpload label="Take or choose a photo of the meter" onUpload={send} waitSeconds={waitSeconds} />}
      <Modal title="Photo of the meter" description={opened && `Saved on ${formatDateTime(opened.capturedAt)}`} isOpen={!!opened} onClose={() => setOpened(undefined)}>
        {opened && <PrivatePhoto photoId={opened.photoId} tenantId={tenantId} alt="Meter" className="max-h-[70svh] w-full object-contain" />}
      </Modal>
    </div>
  )
}
