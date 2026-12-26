import { Camera } from "lucide-react"
import { useEffect, useId, useState } from "react"
import { Message } from "@/components/Message"
import { Spinner } from "@/components/Spinner"
import { Button } from "@/components/ui/button"

const MAX_SIZE = 5 * 1024 * 1024 // the limit of the backend

type PhotoUploadProps = {
  label: string
  onUpload: (photo: File) => Promise<void>
  /** The backend wants some seconds between two photos. Until 0 the button waits. */
  waitSeconds?: number
}

/** Lets the user choose one photo, checks it and shows it. The page that uses it sends the file. After an error the photo stays, so it can be sent again. */
export function PhotoUpload({ label, onUpload, waitSeconds = 0 }: PhotoUploadProps) {
  const id = useId()
  const [photo, setPhoto] = useState<{ file: File; url: string }>()
  const [error, setError] = useState<string>()
  const [isUploading, setIsUploading] = useState(false)

  // The browser keeps the picture in memory until we release it
  useEffect(() => () => void (photo && URL.revokeObjectURL(photo.url)), [photo])

  function choose(file: File | undefined) {
    if (!file) return
    setPhoto(undefined)
    if (!["image/jpeg", "image/png"].includes(file.type)) return setError("Choose a JPEG or PNG image.")
    if (file.size > MAX_SIZE) return setError("The photo is larger than 5 MB.")
    setError(undefined)
    setPhoto({ file, url: URL.createObjectURL(file) })
  }

  async function upload() {
    if (!photo) return
    setIsUploading(true)
    setError(undefined)
    try {
      await onUpload(photo.file)
      setPhoto(undefined)
    } catch (e) {
      setError(e instanceof Error ? e.message : "The photo could not be sent.")
    } finally {
      setIsUploading(false)
    }
  }

  return (
    <div className="space-y-3">
      <label
        htmlFor={id}
        className="hover:bg-accent has-focus-visible:ring-ring/50 flex cursor-pointer flex-col items-center gap-1.5 rounded-lg border border-dashed px-4 py-6 text-sm has-focus-visible:ring-[3px]"
      >
        <Camera className="text-muted-foreground size-6" aria-hidden />
        <span className="font-medium">{label}</span>
        <span className="text-muted-foreground text-xs">JPEG or PNG, at most 5 MB</span>
        <input
          id={id}
          type="file"
          accept="image/jpeg,image/png"
          capture="environment"
          className="sr-only"
          onChange={(event) => {
            choose(event.target.files?.[0])
            event.target.value = "" // so the same file can be chosen again
          }}
        />
      </label>
      {error && <Message type="error">{error}</Message>}
      {photo && (
        <div className="flex items-center gap-3">
          <img src={photo.url} alt="Chosen photo" className="size-16 rounded-md border object-cover" />
          <Button size="sm" disabled={isUploading || waitSeconds > 0} onClick={() => void upload()}>
            {isUploading && <Spinner />}
            {isUploading ? "Uploading" : waitSeconds > 0 ? `Upload in ${waitSeconds} s` : "Upload"}
          </Button>
          <Button size="sm" variant="ghost" disabled={isUploading} onClick={() => setPhoto(undefined)}>Remove</Button>
        </div>
      )}
    </div>
  )
}
