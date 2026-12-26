import { NavLink } from "react-router"
import { useCurrentUser } from "@/auth/AuthContext"
import { getPortal, PORTAL_LABEL } from "@/auth/roles"
import { Wordmark } from "@/components/Wordmark"
import { cn } from "@/lib/utils"
import { getNavigation } from "@/routes/navigation"

/** The menu. The same component is used on the left side and in the drawer on a phone. */
export function Sidebar({ isCollapsed = false, onNavigate }: { isCollapsed?: boolean; onNavigate?: () => void }) {
  const user = useCurrentUser()
  return (
    <div className="bg-sidebar text-sidebar-foreground flex h-full flex-col">
      <div className={cn("border-sidebar-border flex h-16 shrink-0 items-center border-b px-4", isCollapsed && "justify-center px-0")}>
        <Wordmark showText={!isCollapsed} className="text-white" />
      </div>
      <nav aria-label="Main menu" className="flex-1 overflow-y-auto p-3">
        {!isCollapsed && <p className="px-3 pt-1 pb-2 text-xs opacity-75">{PORTAL_LABEL[getPortal(user.role)]}</p>}
        <ul className="space-y-0.5">
          {getNavigation(user).map(({ path, label, icon: Icon }) => (
            <li key={path}>
              <NavLink
                to={path}
                onClick={onNavigate}
                title={isCollapsed ? label : undefined}
                aria-label={label}
                className={({ isActive }) =>
                  cn(
                    "hover:bg-sidebar-accent focus-visible:ring-brand flex h-10 items-center gap-3 rounded-md border-l-2 border-transparent px-3 text-sm outline-none hover:text-white focus-visible:ring-2",
                    isActive && "bg-sidebar-accent border-brand font-medium text-white",
                    isCollapsed && "justify-center px-0",
                  )
                }
              >
                <Icon className="size-4.5 shrink-0" aria-hidden />
                {!isCollapsed && label}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>
      {user.providerName && !isCollapsed && (
        <div className="border-sidebar-border border-t px-6 py-4 text-sm">
          <p className="text-xs opacity-75">Provider</p>
          <p className="truncate font-medium text-white">{user.providerName}</p>
        </div>
      )}
    </div>
  )
}
