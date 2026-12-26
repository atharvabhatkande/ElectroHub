import axios from "axios"
import type { ApiError as ErrorEntry, ApiResponse } from "@/types/api"

/** Every failed request ends as an ApiError. It does not contain the request, because that contains the token. */
export class ApiError extends Error {
  /** HTTP status, or 0 if the server did not answer */
  readonly status: number
  /** Messages for single form fields, for example { fullName: "Cannot be empty" } */
  readonly fieldErrors: Record<string, string>

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.name = "ApiError"
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

const GENERAL_MESSAGE = "Something went wrong. Please try again later."

export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) return error
  if (!axios.isAxiosError<ApiResponse<unknown>>(error)) return new ApiError(0, GENERAL_MESSAGE)
  if (!error.response) return new ApiError(0, "The server cannot be reached. Check that the backend is running.")

  const entries: ErrorEntry[] = error.response.data?.errorResponseList ?? []
  const fieldErrors: Record<string, string> = {}
  for (const entry of entries) {
    if (entry.field) fieldErrors[entry.field] ??= entry.message
  }
  return new ApiError(error.response.status, entries[0]?.message ?? GENERAL_MESSAGE, fieldErrors)
}

export function getErrorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : GENERAL_MESSAGE
}
