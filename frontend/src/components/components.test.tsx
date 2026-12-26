import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { expect, it, vi } from "vitest"
import { ApiError } from "@/api/apiError"
import { DataTable } from "@/components/DataTable"
import { ConfirmDialog } from "@/components/Dialogs"
import { Pagination } from "@/components/Pagination"
import { PhotoUpload } from "@/components/PhotoUpload"

const columns = [{ header: "Name", sortField: "name", cell: (row: string) => row }]

it("the table shows an error instead of old rows", () => {
  render(<DataTable columns={columns} rows={["Old row"]} getRowId={String} error={new ApiError(500, "Failed")} emptyTitle="Empty" />)
  expect(screen.getByText("Failed")).toBeVisible()
  expect(screen.queryByText("Old row")).not.toBeInTheDocument()
})

it("the table reports the wanted order", async () => {
  const onSortChange = vi.fn()
  render(<DataTable columns={columns} rows={["A"]} getRowId={String} emptyTitle="Empty" sort={{ name: "name", sortDirection: "asc" }} onSortChange={onSortChange} />)
  await userEvent.click(screen.getByRole("button", { name: "Name" }))
  expect(onSortChange).toHaveBeenCalledWith({ name: "name", sortDirection: "desc" })
})

it("the pagination counts from 1 and stops at the last page", async () => {
  const onPageChange = vi.fn()
  render(<Pagination page={{ data: [], page: 1, size: 5, totalElements: 10, totalPages: 2, last: true }} onPageChange={onPageChange} />)
  expect(screen.getByText("Page 2 of 2")).toBeVisible()
  expect(screen.getByRole("button", { name: "Next page" })).toBeDisabled()
  await userEvent.click(screen.getByRole("button", { name: "Previous page" }))
  expect(onPageChange).toHaveBeenCalledWith(0)
})

it("the confirmation stays open and shows the reason if it fails", async () => {
  const onClose = vi.fn()
  render(<ConfirmDialog title="Sure?" text="Text" confirmLabel="Yes" isOpen onClose={onClose} onConfirm={() => Promise.reject(new ApiError(409, "Not possible"))} />)
  await userEvent.click(screen.getByRole("button", { name: "Yes" }))
  expect(await screen.findByText("Not possible")).toBeVisible()
  expect(onClose).not.toHaveBeenCalled()
})

it("the photo upload refuses other files", async () => {
  render(<PhotoUpload label="Photo" onUpload={vi.fn()} />)
  await userEvent.setup({ applyAccept: false }).upload(screen.getByLabelText(/Photo/), new File(["x"], "a.pdf", { type: "application/pdf" }))
  expect(screen.getByRole("alert")).toHaveTextContent("Choose a JPEG or PNG image.")
})
