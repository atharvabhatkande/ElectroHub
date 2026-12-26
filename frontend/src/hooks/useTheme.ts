import { useSyncExternalStore } from "react"

export type Theme = "light" | "dark"
const THEME_KEY = "esm.theme"
const listeners = new Set<() => void>()

/** The saved choice, or the setting of the operating system */
function getInitialTheme(): Theme {
  const saved = localStorage.getItem(THEME_KEY)
  if (saved === "light" || saved === "dark") return saved
  return window.matchMedia?.("(prefers-color-scheme: dark)").matches ? "dark" : "light"
}

let theme = getInitialTheme()

export function applyTheme() {
  document.documentElement.classList.toggle("dark", theme === "dark")
}

function toggleTheme() {
  theme = theme === "dark" ? "light" : "dark"
  localStorage.setItem(THEME_KEY, theme)
  applyTheme()
  listeners.forEach((listener) => listener())
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

/** Every component that uses this hook is drawn again when the theme changes */
export function useTheme() {
  return { theme: useSyncExternalStore(subscribe, () => theme), toggleTheme }
}
