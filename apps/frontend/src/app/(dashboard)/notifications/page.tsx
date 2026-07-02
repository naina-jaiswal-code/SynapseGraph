'use client'

import { useState } from 'react'
import useSWR, { mutate } from 'swr'
import { toast } from 'sonner'
import {
  Bell,
  BellOff,
  Briefcase,
  CheckCheck,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Info,
  Sparkles,
  Trash2,
  AlertCircle,
  type LucideIcon,
} from 'lucide-react'
import { Card, CardContent } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils/cn'
import {
  notificationApi,
  type NotificationResponse,
} from '@/lib/api/notification'

const typeIconMap: Record<string, LucideIcon> = {
  ASSIGNMENT_REQUEST: Bell,
  ASSIGNMENT_STATUS: CheckCircle2,
  RECOMMENDATION_READY: Sparkles,
  TASK_UPDATE: Briefcase,
  SYSTEM: Info,
}

type Filter = 'all' | 'unread' | 'archived'

const PAGE_SIZE = 20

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

export default function NotificationsPage() {
  const [page, setPage] = useState(0)
  const [filter, setFilter] = useState<Filter>('all')
  const [archived, setArchived] = useState<NotificationResponse[]>([])

  const {
    data,
    error,
    isLoading,
    mutate: mutateList,
  } = useSWR(`/notifications?page=${page}&size=${PAGE_SIZE}`, () =>
    notificationApi.getNotifications(page, PAGE_SIZE),
  )

  const allNotifications: NotificationResponse[] = data?.data?.data ?? []
  const pagination = data?.data?.pagination

  const visible =
    filter === 'unread'
      ? allNotifications.filter((n) => !n.read)
      : filter === 'archived'
        ? archived
        : allNotifications

  const handleMarkRead = async (n: NotificationResponse) => {
    if (n.read) return
    try {
      await notificationApi.markAsRead(n.id)
      mutateList()
      mutate('/notifications/unread-count')
    } catch {
      toast.error('Failed to mark notification as read')
    }
  }

  const handleMarkAllRead = async () => {
    try {
      await notificationApi.markAllAsRead()
      mutateList()
      mutate('/notifications/unread-count')
      toast.success('All notifications marked as read')
    } catch {
      toast.error('Failed to mark notifications as read')
    }
  }

  const handleArchive = async (n: NotificationResponse) => {
    try {
      await notificationApi.archive(n.id)
      setArchived((prev) => [n, ...prev])
      mutateList()
      mutate('/notifications/unread-count')
      toast.success('Notification archived')
    } catch {
      toast.error('Failed to archive notification')
    }
  }

  if (error) {
    return (
      <div className="flex flex-col items-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load notifications.</p>
        <Button onClick={() => mutateList()}>Try Again</Button>
      </div>
    )
  }

  const totalPages = pagination?.totalPages ?? 1
  const canPrev = page > 0
  const canNext = page < totalPages - 1

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Notifications</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Stay on top of assignment requests and updates
          </p>
        </div>
        <Button variant="outline" size="sm" onClick={handleMarkAllRead}>
          <CheckCheck className="mr-2 h-4 w-4" />
          Mark all read
        </Button>
      </div>

      <div className="flex gap-1 rounded-lg border bg-muted/40 p-1">
        {(['all', 'unread', 'archived'] as Filter[]).map((f) => (
          <button
            key={f}
            type="button"
            onClick={() => setFilter(f)}
            className={cn(
              'flex-1 rounded-md px-3 py-1.5 text-sm font-medium capitalize transition-colors',
              filter === f
                ? 'bg-background text-foreground shadow-sm'
                : 'text-muted-foreground hover:text-foreground',
            )}
          >
            {f}
          </button>
        ))}
      </div>

      {isLoading && !data ? (
        <div className="flex items-center justify-center py-20">
          <div className="h-8 w-8 animate-spin rounded-full border-4 border-muted border-t-foreground" />
        </div>
      ) : visible.length === 0 ? (
        <Card>
          <CardContent className="flex flex-col items-center gap-3 py-12 text-center">
            <BellOff className="h-10 w-10 text-muted-foreground" />
            <p className="text-muted-foreground">
              {filter === 'archived'
                ? 'No archived notifications.'
                : filter === 'unread'
                  ? 'You are all caught up.'
                  : 'No notifications yet.'}
            </p>
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-3">
          {visible.map((n) => {
            const Icon = typeIconMap[n.type] ?? Info
            return (
              <Card
                key={n.id}
                className={cn(
                  'transition-colors',
                  !n.read && filter !== 'archived' && 'border-primary/40 bg-primary/5',
                )}
              >
                <CardContent className="flex items-start gap-4 py-4">
                  <div className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-muted">
                    <Icon className="h-4 w-4 text-muted-foreground" />
                  </div>

                  <button
                    type="button"
                    onClick={() => handleMarkRead(n)}
                    className="min-w-0 flex-1 text-left"
                  >
                    <div className="flex items-center gap-2">
                      <p className="font-medium">{n.title}</p>
                      {!n.read && (
                        <span className="h-2 w-2 shrink-0 rounded-full bg-red-500" />
                      )}
                    </div>
                    <p className="mt-1 text-sm text-muted-foreground">{n.message}</p>
                    <p className="mt-1 text-xs text-muted-foreground">
                      {timeAgo(n.createdAt)}
                    </p>
                  </button>

                  <Button
                    variant="ghost"
                    size="icon"
                    onClick={() => handleArchive(n)}
                    aria-label="Archive notification"
                    className="shrink-0 text-muted-foreground hover:text-destructive"
                  >
                    <Trash2 className="h-4 w-4" />
                  </Button>
                </CardContent>
              </Card>
            )
          })}
        </div>
      )}

      {filter !== 'archived' && (totalPages > 1 || pagination) && (
        <div className="flex items-center justify-between">
          <p className="text-sm text-muted-foreground">
            Page {page + 1} of {Math.max(1, totalPages)}
          </p>
          <div className="flex gap-2">
            <Button
              variant="outline"
              size="sm"
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              disabled={!canPrev}
            >
              <ChevronLeft className="mr-1 h-4 w-4" />
              Prev
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={() => setPage((p) => p + 1)}
              disabled={!canNext}
            >
              Next
              <ChevronRight className="ml-1 h-4 w-4" />
            </Button>
          </div>
        </div>
      )}
    </div>
  )
}
