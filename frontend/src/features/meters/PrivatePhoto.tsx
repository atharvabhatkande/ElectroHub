import { useEffect, useRef } from "react"
import { Skeleton } from "@/components/ui/skeleton"
import { useFile } from "@/hooks/useApiQuery"

type PrivatePhotoProps = { photoId: number; tenantId: string; alt: string; className?: string }

/**
 * A meter photo is private, so a plain <img src="address of the backend"> gets no picture: the browser would send no token.
 * We load the file with Axios and give the image a temporary address (blob:...) that exists only in this browser tab.
 */
export function PrivatePhoto({ photoId, tenantId, alt, className }: PrivatePhotoProps) {
  const { data: file, error } = useFile(`/platform/biller/meter/photos/${photoId}`, { tenantId })
  const image = useRef<HTMLImageElement>(null)

  useEffect(() => {
    if (!file || !image.current) return
    const url = URL.createObjectURL(file)
    image.current.src = url
    return () => URL.revokeObjectURL(url) // frees the memory when the photo leaves the screen
  }, [file])

  if (error) return <p role="alert" className="text-destructive text-xs">The photo could not be loaded.</p>
  if (!file) return <Skeleton className={className} />
  return <img ref={image} alt={alt} className={className} />
}
