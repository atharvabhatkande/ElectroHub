import { Eye, EyeOff } from "lucide-react"
import { useId, useState, type ComponentProps, type ReactNode } from "react"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { NativeSelect } from "@/components/ui/native-select"
import { Textarea } from "@/components/ui/textarea"

type FieldProps = { label: string; error?: string; hint?: string }

/** Label, input, hint and error message in the usual order. The ids connect them for screen readers. */
function Field({ id, label, error, hint, children }: FieldProps & { id: string; children: ReactNode }) {
  return (
    <div className="space-y-1.5">
      <Label htmlFor={id}>{label}</Label>
      {children}
      {hint && !error && (
        <p id={`${id}-text`} className="text-muted-foreground text-xs">
          {hint}
        </p>
      )}
      {error && (
        <p id={`${id}-text`} role="alert" className="text-destructive text-sm">
          {error}
        </p>
      )}
    </div>
  )
}

/** Use it with React Hook Form: <TextField label="Email" error={errors.email?.message} {...register("email")} /> */
export function TextField({ label, error, hint, ...inputProps }: FieldProps & ComponentProps<"input">) {
  const id = useId()
  return (
    <Field id={id} label={label} error={error} hint={hint}>
      <Input id={id} aria-invalid={!!error} aria-describedby={error || hint ? `${id}-text` : undefined} {...inputProps} />
    </Field>
  )
}

/** For longer texts. It grows with the text. */
export function TextAreaField({ label, error, hint, ...inputProps }: FieldProps & ComponentProps<"textarea">) {
  const id = useId()
  return (
    <Field id={id} label={label} error={error} hint={hint}>
      <Textarea id={id} rows={3} aria-invalid={!!error} aria-describedby={error || hint ? `${id}-text` : undefined} {...inputProps} />
    </Field>
  )
}

export function PasswordField({ label, error, hint, ...inputProps }: FieldProps & ComponentProps<"input">) {
  const id = useId()
  const [isVisible, setIsVisible] = useState(false)
  return (
    <Field id={id} label={label} error={error} hint={hint}>
      <div className="relative">
        <Input
          id={id}
          type={isVisible ? "text" : "password"}
          className="pr-10"
          aria-invalid={!!error}
          aria-describedby={error || hint ? `${id}-text` : undefined}
          {...inputProps}
        />
        <button
          type="button"
          onClick={() => setIsVisible(!isVisible)}
          aria-label={isVisible ? `Hide ${label.toLowerCase()}` : `Show ${label.toLowerCase()}`}
          className="text-muted-foreground hover:text-foreground focus-visible:ring-ring/50 absolute inset-y-0 right-0 flex w-10 items-center justify-center rounded-md outline-none focus-visible:ring-[3px]"
        >
          {isVisible ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
        </button>
      </div>
    </Field>
  )
}

export type Option = { value: string | number; label: string }

/** A select box with options from the backend. "options" is undefined while they load. */
export function OptionsField({ options, emptyText, loadError, hint, ...props }: ComponentProps<typeof SelectField> & {
  options: Option[] | undefined
  /** Explains what to do if there is nothing to choose */
  emptyText: string
  loadError?: unknown
}) {
  const firstEntry = options ? "Please choose" : loadError ? "Could not be loaded" : "Loading"
  return (
    <SelectField {...props} hint={options?.length === 0 ? emptyText : hint}>
      <option value="">{firstEntry}</option>
      {options?.map(({ value, label }) => <option key={value} value={value}>{label}</option>)}
    </SelectField>
  )
}

/** The options are normal <option> elements. On a phone the list of the phone opens. */
export function SelectField({ label, error, hint, ...selectProps }: FieldProps & Omit<ComponentProps<"select">, "size">) {
  const id = useId()
  return (
    <Field id={id} label={label} error={error} hint={hint}>
      <div className="[&>div]:w-full">
        <NativeSelect id={id} aria-invalid={!!error} aria-describedby={error || hint ? `${id}-text` : undefined} {...selectProps} />
      </div>
    </Field>
  )
}
