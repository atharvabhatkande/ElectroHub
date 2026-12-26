import { zodResolver } from "@hookform/resolvers/zod"
import { useForm } from "react-hook-form"
import { z } from "zod"
import { DialogForm } from "@/components/DialogForm"
import { Modal } from "@/components/Dialogs"
import { TextAreaField } from "@/components/FormFields"
import { longTextSchema, showFormError } from "@/lib/validation"

type NoteDialogProps = {
  title: string
  description: string
  label: string
  hint: string
  submitLabel: string
  onSave: (note: string) => Promise<void>
  onClose: () => void
}

/** Asks for one note, at most 500 characters. The technician and the call centre both finish their work with it. */
export function NoteDialog({ title, description, label, hint, submitLabel, onSave, onClose }: NoteDialogProps) {
  const { register, handleSubmit, setError, formState } = useForm({ resolver: zodResolver(z.object({ note: longTextSchema(500) })), defaultValues: { note: "" } })
  const { errors, isSubmitting } = formState

  async function submit({ note }: { note: string }) {
    try {
      await onSave(note)
      onClose()
    } catch (error) {
      showFormError(error, setError, ["note"])
    }
  }

  return (
    <Modal title={title} description={description} isOpen onClose={onClose}>
      <DialogForm onSubmit={handleSubmit(submit)} onCancel={onClose} isSubmitting={isSubmitting} submitLabel={submitLabel} error={errors.root?.message}>
        <TextAreaField label={label} hint={hint} error={errors.note?.message} {...register("note")} />
      </DialogForm>
    </Modal>
  )
}
