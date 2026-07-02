'use client'

import { cn } from '@/lib/utils/cn'

interface BandwidthBarProps {
  pct: number
}

export function BandwidthBar({ pct }: BandwidthBarProps) {
  const rounded = Math.round(pct)
  const barColor =
    rounded >= 80
      ? 'bg-success'
      : rounded >= 20
        ? 'bg-warning'
        : 'bg-destructive'

  const statusLabel =
    rounded >= 80
      ? 'Available for new work'
      : rounded >= 20
        ? 'Partially available'
        : 'Fully allocated'

  return (
    <div className="space-y-1.5">
      <div className="flex items-center justify-between text-sm">
        <span className="text-muted-foreground">Bandwidth</span>
        <span className="font-medium">{rounded}%</span>
      </div>
      <div className="h-2 w-full overflow-hidden rounded-full bg-muted">
        <div
          className={cn('h-full rounded-full transition-all', barColor)}
          style={{ width: `${rounded}%` }}
        />
      </div>
      <p className="text-xs text-muted-foreground">{statusLabel}</p>
    </div>
  )
}
