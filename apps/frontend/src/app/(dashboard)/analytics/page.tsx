'use client'

import useSWR from 'swr'
import Link from 'next/link'
import {
  ArrowLeft,
  Briefcase,
  CheckCircle2,
  TrendingUp,
  Activity,
  AlertCircle,
  Loader2,
  Target,
} from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { StatCard } from '@/components/dashboard/StatCard'
import { TeamMemberTable } from '@/components/dashboard/TeamMemberTable'
import { analyticsApi, analyticsFullApi } from '@/lib/api/analytics'
import { useAuthStore } from '@/lib/stores/authStore'

function toPct(v: number): number {
  return v <= 1 ? v * 100 : v
}

function EffectivenessBar({
  label,
  value,
  color,
}: {
  label: string
  value: number
  color: string
}) {
  const pct = Math.max(0, Math.min(100, value))
  return (
    <div>
      <div className="flex items-center justify-between text-sm">
        <span className="text-muted-foreground">{label}</span>
        <span className="font-semibold tabular-nums">{Math.round(pct)}%</span>
      </div>
      <div className="mt-1.5 h-2.5 w-full overflow-hidden rounded-full bg-muted">
        <div
          className="h-full rounded-full transition-all"
          style={{ width: `${pct}%`, backgroundColor: color }}
        />
      </div>
    </div>
  )
}

export default function AnalyticsPage() {
  const { user } = useAuthStore()
  const isManager = user?.roles?.some((r) => r === 'MANAGER' || r === 'ADMIN')

  const {
    data: myData,
    error: myError,
    isLoading: myLoading,
  } = useSWR('/analytics/me', () => analyticsFullApi.getMyAnalytics())

  const {
    data: teamData,
    error: teamError,
    isLoading: teamLoading,
    mutate: mutateTeam,
  } = useSWR(isManager ? '/analytics/team' : null, () => analyticsApi.getTeamAnalytics())

  const {
    data: recData,
    error: recError,
    isLoading: recLoading,
    mutate: mutateRec,
  } = useSWR(isManager ? '/analytics/team/recommendation-effectiveness' : null, () =>
    analyticsFullApi.getRecommendationEffectiveness(),
  )

  const { data: orgData } = useSWR(isManager ? '/analytics/org' : null, () =>
    analyticsFullApi.getOrgAnalytics(),
  )

  const my = myData?.data
  const team = teamData?.data
  const rec = recData?.data
  const org = orgData?.data

  const error = isManager ? (teamError ?? recError) : myError
  const isLoading = isManager
    ? (teamLoading && !teamData) || (recLoading && !recData)
    : myLoading && !myData

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load analytics.</p>
        <Button
          onClick={() => {
            mutateTeam()
            mutateRec()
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

  if (!isManager) {
    return (
      <div className="space-y-8">
        <div className="flex items-center gap-4">
          <Button variant="ghost" size="icon" asChild>
            <Link href="/dashboard">
              <ArrowLeft className="h-5 w-5" />
            </Link>
          </Button>
          <div>
            <h1 className="text-2xl font-bold tracking-tight">My Analytics</h1>
            <p className="mt-1 text-sm text-muted-foreground">
              Your assignment history and profile insights
            </p>
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <StatCard
            label="Profile Completeness"
            value={`${Math.round(my?.profileCompletenessPct ?? 0)}%`}
            icon={Target}
          />
          <StatCard
            label="Total Assignments"
            value={my?.totalAssignments ?? 0}
            icon={Briefcase}
          />
          <StatCard
            label="Completed"
            value={my?.completedAssignments ?? 0}
            icon={CheckCircle2}
          />
          <StatCard
            label="Rec Match Rate"
            value={`${Math.round(toPct(my?.recommendationMatchRate ?? 0))}%`}
            icon={TrendingUp}
          />
        </div>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">Assignment Summary</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">Active Assignments</span>
              <span className="font-semibold tabular-nums">{my?.activeAssignments ?? 0}</span>
            </div>
            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">Completed Assignments</span>
              <span className="font-semibold tabular-nums">{my?.completedAssignments ?? 0}</span>
            </div>
            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">Total Assignments</span>
              <span className="font-semibold tabular-nums">{my?.totalAssignments ?? 0}</span>
            </div>
            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">Recommendation Match Rate</span>
              <span className="font-semibold tabular-nums">{Math.round(toPct(my?.recommendationMatchRate ?? 0))}%</span>
            </div>
          </CardContent>
        </Card>
      </div>
    )
  }

  const avgAcceptance =
    rec != null
      ? Math.round((toPct(rec.top1AcceptanceRate) + toPct(rec.top3AcceptanceRate)) / 2)
      : null

  return (
    <div className="space-y-8">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" asChild>
          <Link href="/dashboard">
            <ArrowLeft className="h-5 w-5" />
          </Link>
        </Button>
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Team Analytics</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Recommendation effectiveness and team performance overview
          </p>
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Total Tasks"
          value={org?.totalTasks ?? '—'}
          icon={Briefcase}
        />
        <StatCard
          label="Active Tasks"
          value={team?.activeTasks ?? 0}
          icon={Activity}
        />
        <StatCard
          label="Completed Assignments"
          value={team?.completedAssignments ?? 0}
          icon={CheckCircle2}
        />
        <StatCard
          label="Avg Recommendation Acceptance"
          value={avgAcceptance != null ? `${avgAcceptance}%` : '—'}
          icon={TrendingUp}
        />
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Target className="h-5 w-5 text-accent" />
            Recommendation Effectiveness
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-5">
          {rec ? (
            <>
              <EffectivenessBar
                label="Top-1 Acceptance Rate"
                value={toPct(rec.top1AcceptanceRate)}
                color="hsl(var(--chart-1))"
              />
              <EffectivenessBar
                label="Top-3 Acceptance Rate"
                value={toPct(rec.top3AcceptanceRate)}
                color="hsl(var(--chart-2))"
              />
              <EffectivenessBar
                label="Override Rate"
                value={toPct(rec.overrideRate)}
                color="hsl(var(--chart-5))"
              />
              <p className="pt-1 text-xs text-muted-foreground">
                Based on {rec.totalRecommendations} total recommendations.
              </p>
            </>
          ) : (
            <p className="text-sm text-muted-foreground">
              No recommendation effectiveness data yet.
            </p>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Team Members</CardTitle>
        </CardHeader>
        <CardContent>
          <TeamMemberTable members={team?.members ?? []} />
        </CardContent>
      </Card>
    </div>
  )
}
