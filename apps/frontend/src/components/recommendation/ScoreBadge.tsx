'use client'

import { cn } from '@/lib/utils/cn'

interface ScoreBadgeProps {
  label: string
  score: number
  max?: number
}

export function ScoreBadge({ label, score, max = 100 }: ScoreBadgeProps) {
  const pct = max > 0 ? (score / max) * 100 : 0
  const dotColor =
    pct >= 70 ? 'bg-success' : pct >= 40 ? 'bg-warning' : 'bg-destructive'

  return (
    <div className="flex items-center justify-between text-sm">
      <span className="text-muted-foreground">{label}</span>
      <div className="flex items-center gap-1.5">
        <span className="font-medium">{Math.round(score)}</span>
        <span className={cn('h-2 w-2 rounded-full', dotColor)} />
      </div>
    </div>
  )
}
