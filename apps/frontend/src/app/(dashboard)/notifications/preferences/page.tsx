'use client'

import { useEffect, useState } from 'react'
import Link from 'next/link'
import useSWR from 'swr'
import { toast } from 'sonner'
import { ArrowLeft, Bell, Loader2, Moon } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Card, CardContent } from '@/components/ui/card'
import { cn } from '@/lib/utils/cn'
import { notificationApi } from '@/lib/api/notification'

interface PrefState {
  inAppEnabled: boolean
  emailEnabled: boolean
  dndStart: string
  dndEnd: string
}

const NOTIFICATION_TYPES: Array<{ value: string; label: string }> = [
  { value: 'ASSIGNMENT_REQUEST', label: 'Assignment Requests' },
  { value: 'ASSIGNMENT_STATUS', label: 'Assignment Status Updates' },
  { value: 'RECOMMENDATION_READY', label: 'Recommendations Ready' },
  { value: 'TASK_UPDATE', label: 'Task Updates' },
  { value: 'SYSTEM', label: 'System Notifications' },
]

function Toggle({
  checked,
  onChange,
  label,
}: {
  checked: boolean
  onChange: (v: boolean) => void
  label: string
}) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={label}
      onClick={() => onChange(!checked)}
      className={cn(
        'relative inline-flex h-6 w-11 shrink-0 items-center rounded-full transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
        checked ? 'bg-primary' : 'bg-muted',
      )}
    >
      <span
        className={cn(
          'inline-block h-4 w-4 transform rounded-full bg-white transition-transform',
          checked ? 'translate-x-6' : 'translate-x-1',
        )}
      />
    </button>
  )
}

export default function NotificationPreferencesPage() {
  const { data, isLoading } = useSWR('/notifications/preferences', () =>
    notificationApi.getPreferences(),
  )

  const [prefs, setPrefs] = useState<Record<string, PrefState>>({})
  const [savingType, setSavingType] = useState<string | null>(null)

  useEffect(() => {
    if (!data?.data) return
    const next: Record<string, PrefState> = {}
    for (const item of data.data) {
      next[item.type] = {
        inAppEnabled: item.inAppEnabled,
        emailEnabled: item.emailEnabled,
        dndStart: item.dndStart ?? '',
        dndEnd: item.dndEnd ?? '',
      }
    }
    setPrefs(next)
  }, [data])

  const getState = (type: string): PrefState =>
    prefs[type] ?? {
      inAppEnabled: true,
      emailEnabled: true,
      dndStart: '',
      dndEnd: '',
    }

  const update = async (type: string, patch: Partial<PrefState>) => {
    const current = getState(type)
    const merged = { ...current, ...patch }
    setPrefs((prev) => ({ ...prev, [type]: merged }))
    setSavingType(type)
    try {
      await notificationApi.updatePreference({
        type,
        inAppEnabled: merged.inAppEnabled,
        emailEnabled: merged.emailEnabled,
        dndStart: merged.dndStart || undefined,
        dndEnd: merged.dndEnd || undefined,
      })
      toast.success('Preference saved')
    } catch {
      toast.error('Failed to save preference')
      setPrefs((prev) => ({ ...prev, [type]: current }))
    } finally {
      setSavingType(null)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" asChild>
          <Link href="/notifications">
            <ArrowLeft className="h-5 w-5" />
          </Link>
        </Button>
        <div>
          <h1 className="text-2xl font-bold tracking-tight">
            Notification Preferences
          </h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Choose how and when you receive notifications
          </p>
        </div>
      </div>

      {isLoading ? (
        <div className="flex items-center justify-center py-20">
          <Loader2 className="h-8 w-8 animate-spin text-muted-foreground" />
        </div>
      ) : (
        <div className="space-y-4">
          {NOTIFICATION_TYPES.map(({ value, label }) => {
            const state = getState(value)
            return (
              <Card key={value}>
                <CardContent className="py-4">
                  <div className="flex flex-wrap items-center justify-between gap-4">
                    <div className="flex items-center gap-3">
                      <div className="flex h-9 w-9 items-center justify-center rounded-full bg-muted">
                        <Bell className="h-4 w-4 text-muted-foreground" />
                      </div>
                      <div>
                        <p className="font-medium">{label}</p>
                        <p className="text-xs text-muted-foreground">
                          {value.replace(/_/g, ' ').toLowerCase()}
                        </p>
                      </div>
                    </div>

                    <div className="flex items-center gap-6">
                      <div className="flex items-center gap-2">
                        <Label className="text-muted-foreground">In-app</Label>
                        <Toggle
                          checked={state.inAppEnabled}
                          onChange={(v) => update(value, { inAppEnabled: v })}
                          label={`Toggle in-app for ${label}`}
                        />
                      </div>
                      <div className="flex items-center gap-2">
                        <Label className="text-muted-foreground">Email</Label>
                        <Toggle
                          checked={state.emailEnabled}
                          onChange={(v) => update(value, { emailEnabled: v })}
                          label={`Toggle email for ${label}`}
                        />
                      </div>
                      {savingType === value && (
                        <Loader2 className="h-4 w-4 animate-spin text-muted-foreground" />
                      )}
                    </div>
                  </div>

                  <div className="mt-4 flex flex-wrap items-end gap-4 border-t pt-4">
                    <div className="flex items-center gap-2 text-muted-foreground">
                      <Moon className="h-4 w-4" />
                      <span className="text-sm">Do not disturb</span>
                    </div>
                    <div className="space-y-1.5">
                      <Label htmlFor={`dnd-start-${value}`} className="text-xs">
                        Start
                      </Label>
                      <Input
                        id={`dnd-start-${value}`}
                        type="time"
                        className="w-36"
                        value={state.dndStart}
                        onChange={(e) =>
                          update(value, { dndStart: e.target.value })
                        }
                      />
                    </div>
                    <div className="space-y-1.5">
                      <Label htmlFor={`dnd-end-${value}`} className="text-xs">
                        End
                      </Label>
                      <Input
                        id={`dnd-end-${value}`}
                        type="time"
                        className="w-36"
                        value={state.dndEnd}
                        onChange={(e) =>
                          update(value, { dndEnd: e.target.value })
                        }
                      />
                    </div>
                  </div>
                </CardContent>
              </Card>
            )
          })}
        </div>
      )}

      <Button variant="outline" asChild>
        <Link href="/notifications">Back to Notifications</Link>
      </Button>
    </div>
  )
}
