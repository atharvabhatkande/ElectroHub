import "@testing-library/jest-dom/vitest"
import { cleanup, configure } from "@testing-library/react"
import { afterEach, beforeEach } from "vitest"
import { endSession } from "@/auth/session"

// The first test of a file also loads the code of its page. On a busy computer that takes longer than the usual second.
configure({ asyncUtilTimeout: 4000 })

// Every test starts logged out and with an empty browser storage
beforeEach(() => {
  endSession()
  localStorage.clear()
})

afterEach(cleanup)
