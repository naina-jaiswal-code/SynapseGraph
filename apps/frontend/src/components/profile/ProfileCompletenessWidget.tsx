'use client'

import { cn } from '@/lib/utils/cn'

interface ProfileCompletenessWidgetProps {
  completenessPct: number
}

export function ProfileCompletenessWidget({
  completenessPct,
}: ProfileCompletenessWidgetProps) {
  const rounded = Math.round(completenessPct)
  const colorClass =
    rounded >= 80
      ? 'bg-success'
      : rounded >= 50
        ? 'bg-warning'
        : 'bg-destructive'

  return (
    <div className="rounded-lg border bg-card p-4">
      <div className="flex items-center justify-between">
        <h3 className="text-sm font-semibold">Profile Completeness</h3>
        <span className="text-2xl font-bold">{rounded}%</span>
      </div>
      <div className="mt-3 h-2 w-full overflow-hidden rounded-full bg-muted">
        <div
          className={cn('h-full rounded-full transition-all duration-500', colorClass)}
          style={{ width: `${rounded}%` }}
        />
      </div>
      <p className="mt-2 text-xs text-muted-foreground">
        {rounded >= 100
          ? 'Your profile is complete!'
          : 'Complete your profile to improve your match rate.'}
      </p>
    </div>
  )
}
