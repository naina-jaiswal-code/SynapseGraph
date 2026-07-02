'use client'

import { useEffect, useRef, useState } from 'react'
import Link from 'next/link'
import useSWR from 'swr'
import { toast } from 'sonner'
import {
  Bell,
  BellOff,
  Briefcase,
  CheckCheck,
  CheckCircle2,
  Info,
  Sparkles,
  type LucideIcon,
} from 'lucide-react'
import { notificationApi, type NotificationResponse } from '@/lib/api/notification'
import { cn } from '@/lib/utils/cn'

const typeIconMap: Record<string, LucideIcon> = {
  ASSIGNMENT_REQUEST: Bell,
  ASSIGNMENT_STATUS: CheckCircle2,
  RECOMMENDATION_READY: Sparkles,
  TASK_UPDATE: Briefcase,
  SYSTEM: Info,
}

function timeAgo(iso: string): string {
  const date = new Date(iso)
  const diff = Math.max(0, Date.now() - date.getTime())
  const sec = Math.floor(diff / 1000)
  if (sec < 60) return 'just now'
  const min = Math.floor(sec / 60)
  if (min < 60) return `${min}m ago`
  const hr = Math.floor(min / 60)
  if (hr < 24) return `${hr}h ago`
  const day = Math.floor(hr / 24)
  if (day < 7) return `${day}d ago`
  return date.toLocaleDateString()
}

export function NotificationBell() {
  const [open, setOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement>(null)

  const {
    data: unreadData,
    mutate: mutateUnread,
  } = useSWR('/notifications/unread-count', () => notificationApi.getUnreadCount(), {
    refreshInterval: 30000,
  })

  const {
    data: notifData,
    mutate: mutateNotifs,
  } = useSWR('/notifications?dropdown=1', () => notificationApi.getNotifications(0, 5))

  const unreadCount = unreadData?.data?.unreadCount ?? 0
  const notifications: NotificationResponse[] = notifData?.data?.data ?? []

  useEffect(() => {
    if (!open) return
    function handleClick(e: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setOpen(false)
      }
    }
    document.addEventListener('mousedown', handleClick)
    return () => document.removeEventListener('mousedown', handleClick)
  }, [open])

  const handleMarkAllRead = async () => {
    try {
      await notificationApi.markAllAsRead()
      mutateUnread()
      mutateNotifs()
      toast.success('All notifications marked as read')
    } catch {
      toast.error('Failed to mark notifications as read')
    }
  }

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        aria-label="Notifications"
        onClick={() => setOpen((v) => !v)}
        className="relative rounded-md p-2 text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
      >
        <Bell className="h-5 w-5" />
        {unreadCount > 0 && (
          <span
            className={cn(
              'absolute right-0.5 top-0.5 flex h-4 min-w-4 items-center justify-center rounded-full px-1 text-[10px] font-bold text-white',
              'bg-red-500',
            )}
          >
            {unreadCount > 9 ? '9+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 top-full z-50 mt-2 w-80 overflow-hidden rounded-lg border bg-card text-card-foreground shadow-lg">
          <div className="flex items-center justify-between border-b px-3 py-2">
            <span className="text-sm font-semibold">Notifications</span>
            <button
              type="button"
              onClick={handleMarkAllRead}
              className="flex items-center gap-1 text-xs text-muted-foreground transition-colors hover:text-foreground"
            >
              <CheckCheck className="h-3.5 w-3.5" />
              Mark all read
            </button>
          </div>

          <div className="max-h-80 divide-y overflow-y-auto">
            {notifications.length === 0 ? (
              <div className="flex flex-col items-center gap-2 px-3 py-8 text-center">
                <BellOff className="h-6 w-6 text-muted-foreground" />
                <p className="text-sm text-muted-foreground">No notifications</p>
              </div>
            ) : (
              notifications.map((n) => {
                const Icon = typeIconMap[n.type] ?? Info
                return (
                  <div key={n.id} className="flex gap-3 px-3 py-3">
                    <div className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-muted">
                      <Icon className="h-4 w-4 text-muted-foreground" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2">
                        <p className="truncate text-sm font-medium">{n.title}</p>
                        {!n.read && (
                          <span className="h-2 w-2 shrink-0 rounded-full bg-red-500" />
                        )}
                      </div>
                      <p className="mt-0.5 line-clamp-2 text-xs text-muted-foreground">
                        {n.message}
                      </p>
                      <p className="mt-1 text-[11px] text-muted-foreground">
                        {timeAgo(n.createdAt)}
                      </p>
                    </div>
                  </div>
                )
              })
            )}
          </div>

          <div className="border-t px-3 py-2 text-center">
            <Link
              href="/notifications"
              onClick={() => setOpen(false)}
              className="text-sm font-medium text-primary hover:underline"
            >
              View all
            </Link>
          </div>
        </div>
      )}
    </div>
  )
}
