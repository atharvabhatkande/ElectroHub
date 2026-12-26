import { ChevronDown, LogOut, UserRound } from "lucide-react"
import { Link } from "react-router"
import { useAuth, useCurrentUser } from "@/auth/AuthContext"
import { getRoleLabel } from "@/auth/roles"
import { Button } from "@/components/ui/button"
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuLabel, DropdownMenuSeparator, DropdownMenuTrigger } from "@/components/ui/dropdown-menu"
import { getProfilePath } from "@/routes/navigation"

export function UserMenu() {
  const { logout } = useAuth()
  const user = useCurrentUser()
  const name = user.fullName ?? user.email
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" className="h-11 gap-2.5 px-2" aria-label="User menu">
          <span className="bg-primary text-primary-foreground flex size-8 items-center justify-center rounded-full text-sm">
            {name[0].toUpperCase()}
          </span>
          <span className="hidden max-w-40 text-left leading-tight md:block">
            <span className="block truncate text-sm">{name}</span>
            <span className="text-muted-foreground block text-xs font-normal">{getRoleLabel(user.role)}</span>
          </span>
          <ChevronDown className="text-muted-foreground hidden md:block" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-60">
        <DropdownMenuLabel className="font-normal">
          <span className="block truncate font-medium">{name}</span>
          <span className="text-muted-foreground block truncate text-xs">{user.email}</span>
          <span className="text-muted-foreground block text-xs">
            {getRoleLabel(user.role)}{user.providerName && `, ${user.providerName}`}
          </span>
        </DropdownMenuLabel>
        <DropdownMenuSeparator />
        <DropdownMenuItem asChild>
          <Link to={getProfilePath(user)}><UserRound /> My profile</Link>
        </DropdownMenuItem>
        <DropdownMenuItem onSelect={() => void logout()}>
          <LogOut /> Log out
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
