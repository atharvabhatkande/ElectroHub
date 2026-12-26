import { Search, X } from "lucide-react"
import { useEffect, useRef, useState, type ReactNode } from "react"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { NativeSelect, NativeSelectOption } from "@/components/ui/native-select"

/** Row above a table for the search and the filters */
export function FilterBar({ children }: { children: ReactNode }) {
  return <div className="mb-4 flex flex-wrap items-center gap-3">{children}</div>
}

/** Reports the text 300 ms after the last key, so not every letter becomes a request */
export function SearchInput({ label, startText = "", onSearch }: { label: string; startText?: string; onSearch: (text: string) => void }) {
  const [text, setText] = useState(startText)
  const timer = useRef<number>(undefined)
  useEffect(() => () => window.clearTimeout(timer.current), [])

  function change(newText: string) {
    setText(newText)
    window.clearTimeout(timer.current)
    timer.current = window.setTimeout(() => onSearch(newText.trim()), 300)
  }

  return (
    <div className="relative w-full sm:w-64">
      <Search className="text-muted-foreground absolute top-2.5 left-3 size-4" aria-hidden />
      <Input type="search" className="pl-9" aria-label={label} placeholder={label} value={text} onChange={(event) => change(event.target.value)} />
    </div>
  )
}

type FilterSelectProps = {
  label: string
  value: string
  onChange: (value: string) => void
  options: { value: string; label: string }[]
  disabled?: boolean
}

/** The first entry has the value "" and means "no filter" */
export function FilterSelect({ label, value, onChange, options, disabled }: FilterSelectProps) {
  return (
    <NativeSelect aria-label={label} value={value} disabled={disabled} onChange={(event) => onChange(event.target.value)}>
      <NativeSelectOption value="">{label}: all</NativeSelectOption>
      {options.map((option) => (
        <NativeSelectOption key={option.value} value={option.value}>{option.label}</NativeSelectOption>
      ))}
    </NativeSelect>
  )
}

/** A filter that comes from another page, for example the bills of one customer. The user can only remove it. */
export function FixedFilter({ text, onRemove }: { text: string; onRemove: () => void }) {
  return (
    <span className="bg-muted flex items-center gap-1 rounded-md border py-0.5 pr-0.5 pl-3 text-sm">
      {text}
      <Button variant="ghost" size="icon-sm" aria-label={`Remove filter: ${text}`} onClick={onRemove}><X /></Button>
    </span>
  )
}
