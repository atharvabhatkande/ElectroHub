import { Building2, ShieldCheck, Wrench } from "lucide-react"
import type { ReactNode } from "react"
import { ThemeButton } from "@/components/ThemeButton"
import { Wordmark } from "@/components/Wordmark"
import { usePageTitle } from "@/hooks/usePageTitle"

const POINTS = [
  { icon: Building2, text: "Customers, meters and bills of several electricity providers in one place" },
  { icon: Wrench, text: "Installations and complaints, from the request to the finished work" },
  { icon: ShieldCheck, text: "Every provider sees only its own data" },
]

/** Login and registration: a navy area on the left on large screens, the form on the right */
export function AuthLayout({ title, description, children }: { title: string; description: string; children: ReactNode }) {
  usePageTitle(title)
  return (
    <div className="grid min-h-svh lg:grid-cols-[2fr_3fr]">
      <aside className="bg-sidebar text-sidebar-foreground hidden flex-col justify-between p-10 lg:flex">
        <Wordmark className="text-white" />
        <div className="max-w-sm space-y-6">
          <p className="text-2xl leading-snug font-semibold text-white">Field service for electricity providers</p>
          <ul className="space-y-4 text-sm">
            {POINTS.map(({ icon: Icon, text }) => (
              <li key={text} className="flex gap-3">
                <Icon className="text-brand mt-0.5 size-4.5 shrink-0" aria-hidden />
                {text}
              </li>
            ))}
          </ul>
        </div>
        <p className="text-xs opacity-70">Access only by invitation</p>
      </aside>
      <div className="flex flex-col">
        <header className="flex items-center justify-between p-4">
          <Wordmark className="lg:invisible" />
          <ThemeButton />
        </header>
        <main className="mx-auto flex w-full max-w-md flex-1 flex-col justify-center px-4 pb-16">
          <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
          <p className="text-muted-foreground mt-1.5 mb-6 text-sm">{description}</p>
          {children}
        </main>
      </div>
    </div>
  )
}
