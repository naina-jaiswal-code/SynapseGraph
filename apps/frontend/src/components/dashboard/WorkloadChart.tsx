'use client'

import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { cn } from '@/lib/utils/cn'
import type { WorkloadItem } from '@/lib/api/analytics'

interface WorkloadChartProps {
  items: WorkloadItem[]
}

function getBarColor(bandwidthPct: number): string {
  if (bandwidthPct >= 80) return 'bg-success'
  if (bandwidthPct >= 20) return 'bg-warning'
  return 'bg-destructive'
}

export function WorkloadChart({ items }: WorkloadChartProps) {
  const sorted = [...items].sort((a, b) => a.bandwidthPct - b.bandwidthPct)

  return (
    <Card>
      <CardHeader>
        <CardTitle>Workload Distribution</CardTitle>
      </CardHeader>
      <CardContent>
        {sorted.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            No workload data available.
          </p>
        ) : (
          <div className="space-y-4">
            {sorted.map((item) => (
              <div key={item.userId} className="space-y-1">
                <div className="flex items-center justify-between text-sm">
                  <span className="font-medium">
                    {item.firstName} {item.lastName}
                  </span>
                  <span className="text-muted-foreground">
                    {item.activeAssignments} active
                  </span>
                </div>
                <div className="flex items-center gap-3">
                  <div className="h-2.5 flex-1 overflow-hidden rounded-full bg-muted">
                    <div
                      className={cn(
                        'h-full rounded-full transition-all',
                        getBarColor(item.bandwidthPct),
                      )}
                      style={{
                        width: `${Math.min(Math.max(item.bandwidthPct, 0), 100)}%`,
                      }}
                    />
                  </div>
                  <span className="w-12 text-right text-sm font-medium tabular-nums">
                    {item.bandwidthPct}%
                  </span>
                </div>
              </div>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  )
}
