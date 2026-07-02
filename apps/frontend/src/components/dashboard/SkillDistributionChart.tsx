'use client'

import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { cn } from '@/lib/utils/cn'
import type { SkillDistributionItem } from '@/lib/api/analytics'

interface SkillDistributionChartProps {
  items: SkillDistributionItem[]
}

const CHART_COLORS = [
  'bg-chart-1',
  'bg-chart-2',
  'bg-chart-3',
  'bg-chart-4',
  'bg-chart-5',
]

export function SkillDistributionChart({
  items,
}: SkillDistributionChartProps) {
  const top = [...items]
    .sort((a, b) => b.developerCount - a.developerCount)
    .slice(0, 10)

  const maxCount =
    top.length > 0 ? Math.max(...top.map((i) => i.developerCount)) : 0

  return (
    <Card>
      <CardHeader>
        <CardTitle>Skill Distribution</CardTitle>
      </CardHeader>
      <CardContent>
        {top.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            No skill data available.
          </p>
        ) : (
          <div className="space-y-3">
            {top.map((item, idx) => (
              <div key={item.skillName} className="space-y-1">
                <div className="flex items-center justify-between text-sm">
                  <span className="font-medium">{item.skillName}</span>
                  <span className="text-muted-foreground tabular-nums">
                    {item.developerCount} dev
                    {item.developerCount === 1 ? '' : 's'}
                  </span>
                </div>
                <div className="h-2.5 w-full overflow-hidden rounded-full bg-muted">
                  <div
                    className={cn(
                      'h-full rounded-full transition-all',
                      CHART_COLORS[idx % CHART_COLORS.length],
                    )}
                    style={{
                      width: `${maxCount > 0 ? (item.developerCount / maxCount) * 100 : 0}%`,
                    }}
                  />
                </div>
              </div>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  )
}
