'use client'

import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { NotificationBell } from '@/components/notification/NotificationBell'

export function Header() {
  return (
    <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b bg-background px-6">
      <div className="flex-1" />

      <div className="flex items-center gap-4">
        <NotificationBell />

        <Avatar className="h-9 w-9 border border-border">
          <AvatarFallback className="bg-primary text-xs font-medium text-primary-foreground">
            SG
          </AvatarFallback>
        </Avatar>
      </div>
    </header>
  )
}
