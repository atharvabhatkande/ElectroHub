import type { FieldValues, Path, UseFormSetError } from "react-hook-form"
import { z } from "zod"
import { ApiError, getErrorMessage } from "@/api/apiError"

// The same rules as in the backend. They only save a round trip, the backend checks everything again.
export const emailSchema = z.string().trim().pipe(z.email("Enter a valid email address"))
export const fullNameSchema = z
  .string()
  .trim()
  .regex(/^\p{L}[\p{L}\p{M} .'-]{1,99}$/u, "Use 2 to 100 letters. Spaces, dots, apostrophes and hyphens are allowed")
export const organisationIdSchema = z.string().trim().pipe(z.guid("Enter the complete organisation ID from your invitation email"))

/** For select boxes: the first entry "Please choose" has the value "" */
export const choiceSchema = z.string().min(1, "Please choose")
export const nameSchema = z.string().trim().min(1, "Enter a name").max(100, "Use at most 100 characters")
export const mobileSchema = z.string().trim().regex(/^\+?[0-9]{10,15}$/, "Enter 10 to 15 digits, without spaces")
export const pincodeSchema = z.string().trim().regex(/^[1-9]\d{5}$/, "A pincode has 6 digits")
export const requiredTextSchema = z.string().trim().min(1, "Cannot be empty").max(255, "Use at most 255 characters")
/** Number fields stay text in the form, so "" is not confused with 0. Use Number(...) when sending. */
export const countSchema = z.string().trim().regex(/^\d{1,9}$/, "Enter a whole number, 0 or more")

/** The number on a meter */
export const readingSchema = z.string().trim().regex(/^\d{1,12}$/, "Enter the whole number on the meter, 0 or more")
export function longTextSchema(maxLength: number) {
  return z.string().trim().min(1, "Cannot be empty").max(maxLength, `Use at most ${maxLength} characters`)
}

/** The backend makes the name of the database schema from it, so special characters are not possible */
export const providerNameSchema = z
  .string()
  .trim()
  .regex(/^[A-Za-z][A-Za-z0-9 ]{1,49}$/, "Start with a letter. Use 2 to 50 letters, digits and spaces")

/** Writes the messages of the backend below the right fields. Returns true if there was at least one. */
export function showFieldErrors<T extends FieldValues>(error: unknown, setError: UseFormSetError<T>, fields: Path<T>[]) {
  if (!(error instanceof ApiError)) return false
  const known = fields.filter((field) => error.fieldErrors[field])
  known.forEach((field) => setError(field, { message: error.fieldErrors[field] }))
  return known.length > 0
}

/**
 * Shows an error of the backend in a form: below the fields it names, otherwise above the form (errors.root).
 * "messages" replaces the text for a status, for example { 409: "This state already exists" }.
 */
export function showFormError<T extends FieldValues>(
  error: unknown, setError: UseFormSetError<T>, fields: Path<T>[], messages: Record<number, string> = {},
) {
  if (showFieldErrors(error, setError, fields)) return
  const ownMessage = error instanceof ApiError ? messages[error.status] : undefined
  setError("root", { message: ownMessage ?? getErrorMessage(error) })
}
