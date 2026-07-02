'use client'

import useSWR from 'swr'
import Link from 'next/link'
import {
  ArrowLeft,
  Users,
  UserCog,
  ShieldCheck,
  Briefcase,
  AlertCircle,
  Loader2,
} from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { StatCard } from '@/components/dashboard/StatCard'
import { analyticsFullApi, type SkillGapItem } from '@/lib/api/analytics'
import { cn } from '@/lib/utils/cn'

function SkillGapChart({ items }: { items: SkillGapItem[] }) {
  if (items.length === 0) {
    return (
      <p className="py-6 text-center text-sm text-muted-foreground">
        No skill gap data available.
      </p>
    )
  }

  return (
    <div className="space-y-5">
      {items.map((item) => {
        const max = Math.max(item.requiredCount, item.availableCount, 1)
        const requiredWidth = (item.requiredCount / max) * 100
        const availableWidth = (item.availableCount / max) * 100
        const shortage = item.gap > 0
        return (
          <div key={item.skillName}>
            <div className="flex items-center justify-between">
              <span className="text-sm font-medium">{item.skillName}</span>
              <Badge
                className={cn(
                  'border-transparent',
                  shortage
                    ? 'bg-destructive/15 text-destructive'
                    : 'bg-success/15 text-success',
                )}
              >
                {shortage ? `Shortage of ${item.gap}` : `Surplus of ${Math.abs(item.gap)}`}
              </Badge>
            </div>
            <div className="mt-2 space-y-1.5">
              <div className="flex items-center gap-2">
                <span className="w-16 shrink-0 text-xs text-muted-foreground">
                  Available
                </span>
                <div className="h-3 flex-1 overflow-hidden rounded-full bg-muted">
                  <div
                    className="h-full rounded-full bg-success transition-all"
                    style={{ width: `${availableWidth}%` }}
                  />
                </div>
                <span className="w-8 shrink-0 text-right text-xs font-medium tabular-nums">
                  {item.availableCount}
                </span>
              </div>
              <div className="flex items-center gap-2">
                <span className="w-16 shrink-0 text-xs text-muted-foreground">
                  Required
                </span>
                <div className="h-3 flex-1 overflow-hidden rounded-full bg-muted">
                  <div
                    className="h-full rounded-full bg-primary transition-all"
                    style={{ width: `${requiredWidth}%` }}
                  />
                </div>
                <span className="w-8 shrink-0 text-right text-xs font-medium tabular-nums">
                  {item.requiredCount}
                </span>
              </div>
            </div>
          </div>
        )
      })}
    </div>
  )
}

export default function OrgAnalyticsPage() {
  const {
    data: orgData,
    error: orgError,
    isLoading: orgLoading,
    mutate: mutateOrg,
  } = useSWR('/analytics/org', () => analyticsFullApi.getOrgAnalytics())

  const {
    data: gapsData,
    error: gapsError,
    isLoading: gapsLoading,
    mutate: mutateGaps,
  } = useSWR('/analytics/org/skill-gaps', () => analyticsFullApi.getSkillGaps())

  const org = orgData?.data
  const gaps = gapsData?.data ?? []

  const error = orgError ?? gapsError
  const isLoading = (orgLoading && !orgData) || (gapsLoading && !gapsData)

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load organization analytics.</p>
        <Button
          onClick={() => {
            mutateOrg()
            mutateGaps()
          }}
        >
          Try Again
        </Button>
      </div>
    )
  }

  if (isLoading) {
    return (
      <div className="flex items-center justify-center py-20">
        <Loader2 className="h-8 w-8 animate-spin text-muted-foreground" />
      </div>
    )
  }

  const roles: Array<{ label: string; count: number; color: string }> = [
    { label: 'Developers', count: org?.totalDevelopers ?? 0, color: 'bg-blue-100 text-blue-700' },
    { label: 'Managers', count: org?.totalManagers ?? 0, color: 'bg-purple-100 text-purple-700' },
    { label: 'Admins', count: org?.totalAdmins ?? 0, color: 'bg-amber-100 text-amber-700' },
  ]

  return (
    <div className="space-y-8">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" asChild>
          <Link href="/analytics">
            <ArrowLeft className="h-5 w-5" />
          </Link>
        </Button>
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Organization Analytics</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Workforce composition and skill gap analysis
          </p>
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Total Developers"
          value={org?.totalDevelopers ?? 0}
          icon={Users}
        />
        <StatCard
          label="Total Managers"
          value={org?.totalManagers ?? 0}
          icon={UserCog}
        />
        <StatCard
          label="Avg Profile Completeness"
          value={`${Math.round(org?.avgProfileCompleteness ?? 0)}%`}
          icon={ShieldCheck}
        />
        <StatCard
          label="Total Tasks"
          value={org?.totalTasks ?? 0}
          icon={Briefcase}
        />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="text-base">Role Distribution</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex flex-wrap gap-3">
              {roles.map((role) => (
                <div
                  key={role.label}
                  className={cn(
                    'flex items-center gap-2 rounded-lg px-4 py-3',
                    role.color,
                  )}
                >
                  <span className="text-2xl font-bold tabular-nums">{role.count}</span>
                  <span className="text-sm font-medium">{role.label}</span>
                </div>
              ))}
            </div>
            <div className="mt-4 grid grid-cols-2 gap-3 text-sm">
              <div className="flex items-center justify-between rounded-md border px-3 py-2">
                <span className="text-muted-foreground">Total Assignments</span>
                <span className="font-medium tabular-nums">
                  {org?.totalAssignments ?? 0}
                </span>
              </div>
              <div className="flex items-center justify-between rounded-md border px-3 py-2">
                <span className="text-muted-foreground">Completed</span>
                <span className="font-medium tabular-nums">
                  {org?.completedAssignments ?? 0}
                </span>
              </div>
              <div className="flex items-center justify-between rounded-md border px-3 py-2">
                <span className="text-muted-foreground">Active Tasks</span>
                <span className="font-medium tabular-nums">
                  {org?.activeTasks ?? 0}
                </span>
              </div>
              <div className="flex items-center justify-between rounded-md border px-3 py-2">
                <span className="text-muted-foreground">Total Tasks</span>
                <span className="font-medium tabular-nums">
                  {org?.totalTasks ?? 0}
                </span>
              </div>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">Skill Gaps</CardTitle>
          </CardHeader>
          <CardContent>
            <SkillGapChart items={gaps} />
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
