import { Message } from "@/components/Message"

/** Explains why there is no "Add" button */
export function OnlyHeadsHint({ text }: { text: string }) {
  return <div className="mb-4"><Message type="info">{text}</Message></div>
}
