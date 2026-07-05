'use client'

import { useRouter } from 'next/navigation'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { NotificationBell } from '@/components/notification/NotificationBell'
import { useAuthStore } from '@/lib/stores/authStore'
import { authApi } from '@/lib/api/auth'
import { LogOut } from 'lucide-react'

export function Header() {
  const router = useRouter()
  const { user, refreshToken, clearAuth } = useAuthStore()

  const handleLogout = async () => {
    try {
      if (refreshToken) {
        await authApi.logout(refreshToken)
      }
    } catch {
      // ignore — token may already be expired
    }
    clearAuth()
    router.push('/login')
  }

  const initials = user
    ? `${user.firstName?.[0] ?? ''}${user.lastName?.[0] ?? ''}`.toUpperCase()
    : 'SG'

  return (
    <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b bg-background px-6">
      <div className="flex-1" />

      <div className="flex items-center gap-4">
        <NotificationBell />

        <Avatar className="h-9 w-9 border border-border">
          <AvatarFallback className="bg-primary text-xs font-medium text-primary-foreground">
            {initials}
          </AvatarFallback>
        </Avatar>

        <Button variant="ghost" size="icon" onClick={handleLogout} title="Logout">
          <LogOut className="h-4 w-4" />
        </Button>
      </div>
    </header>
  )
}
