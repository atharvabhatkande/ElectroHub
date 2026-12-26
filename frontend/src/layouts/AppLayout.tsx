import { Menu, PanelLeft } from "lucide-react"
import { Suspense, useState } from "react"
import { Link, Outlet, useLocation } from "react-router"
import { useCurrentUser } from "@/auth/AuthContext"
import { Spinner } from "@/components/Spinner"
import { ThemeButton } from "@/components/ThemeButton"
import { Button } from "@/components/ui/button"
import { Sheet, SheetContent, SheetTitle } from "@/components/ui/sheet"
import { usePageTitle } from "@/hooks/usePageTitle"
import { Sidebar } from "@/layouts/Sidebar"
import { UserMenu } from "@/layouts/UserMenu"
import { cn } from "@/lib/utils"
import { getHomePath, getNavigation, getProfilePath } from "@/routes/navigation"

const COLLAPSED_KEY = "esm.sidebarCollapsed"

/** The frame of every page behind the login: menu, top bar, and the page in <Outlet /> */
export function AppLayout() {
  const user = useCurrentUser()
  const { pathname } = useLocation()
  const [isDrawerOpen, setIsDrawerOpen] = useState(false)
  // Without an own choice the menu is narrow on a tablet
  const [isCollapsed, setIsCollapsed] = useState(() => {
    const saved = localStorage.getItem(COLLAPSED_KEY)
    return saved ? saved === "true" : window.innerWidth < 1024
  })

  const page = getNavigation(user).find((item) => item.path === pathname)
  const title = pathname === getProfilePath(user) ? "My profile" : (page?.label ?? "Access denied")
  const homePath = getHomePath(user)

  usePageTitle(title)

  function toggleCollapsed() {
    localStorage.setItem(COLLAPSED_KEY, String(!isCollapsed))
    setIsCollapsed(!isCollapsed)
  }

  return (
    <div className="flex min-h-svh">
      <aside className={cn("sticky top-0 hidden h-svh shrink-0 md:block print:hidden", isCollapsed ? "w-16" : "w-60")}>
        <Sidebar isCollapsed={isCollapsed} />
      </aside>

      <Sheet open={isDrawerOpen} onOpenChange={setIsDrawerOpen}>
        <SheetContent side="left" className="w-64 gap-0 border-0 p-0 [&>button]:text-white" aria-describedby={undefined}>
          <SheetTitle className="sr-only">Menu</SheetTitle>
          <Sidebar onNavigate={() => setIsDrawerOpen(false)} />
        </SheetContent>
      </Sheet>

      {/* min-w-0 lets wide tables scroll inside the page instead of making the page wider */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="bg-card sticky top-0 z-10 flex h-16 items-center gap-2 border-b px-3 sm:px-5 print:hidden">
          <Button variant="ghost" size="icon" className="md:hidden" aria-label="Open menu" onClick={() => setIsDrawerOpen(true)}>
            <Menu />
          </Button>
          <Button
            variant="ghost" size="icon" className="hidden md:inline-flex"
            aria-label={isCollapsed ? "Widen menu" : "Narrow menu"} onClick={toggleCollapsed}
          >
            <PanelLeft />
          </Button>
          <nav aria-label="Breadcrumb" className="min-w-0 flex-1 text-sm">
            <ol className="flex items-center gap-2">
              {pathname !== homePath && (
                <li className="text-muted-foreground hidden sm:block">
                  <Link to={homePath} className="hover:text-foreground">Dashboard</Link>
                  <span aria-hidden className="ml-2">/</span>
                </li>
              )}
              <li aria-current="page" className="truncate font-medium">{title}</li>
            </ol>
          </nav>
          <ThemeButton />
          <UserMenu />
        </header>
        <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6">
          {/* The key starts a new page without the state of the previous one */}
          <Suspense fallback={<div role="status" className="text-muted-foreground flex justify-center py-16"><Spinner className="size-6" /><span className="sr-only">Loading</span></div>}>
            <Outlet key={pathname} />
          </Suspense>
        </main>
      </div>
    </div>
  )
}
