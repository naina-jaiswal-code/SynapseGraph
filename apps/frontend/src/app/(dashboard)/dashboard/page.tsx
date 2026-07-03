'use client'

import { useMemo, useState } from 'react'
import useSWR from 'swr'
import Link from 'next/link'
import { Users, Briefcase, Clock, AlertCircle, Loader2, Search, Target, CheckCircle2, TrendingUp } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { StatCard } from '@/components/dashboard/StatCard'
import { WorkloadChart } from '@/components/dashboard/WorkloadChart'
import { SkillDistributionChart } from '@/components/dashboard/SkillDistributionChart'
import { TeamMemberTable } from '@/components/dashboard/TeamMemberTable'
import { analyticsApi, analyticsFullApi } from '@/lib/api/analytics'
import { taskApi } from '@/lib/api/task'
import { useAuthStore } from '@/lib/stores/authStore'
import type { Assignment } from '@/lib/types'

export default function DashboardPage() {
  const { user } = useAuthStore()
  const isManager = user?.roles?.some((r) => r === 'MANAGER' || r === 'ADMIN')
  const [search, setSearch] = useState('')

  const {
    data: teamData,
    error: teamError,
    isLoading: teamLoading,
    mutate: mutateTeam,
  } = useSWR(isManager ? '/analytics/team' : null, () => analyticsApi.getTeamAnalytics())

  const {
    data: workloadData,
    error: workloadError,
    isLoading: workloadLoading,
    mutate: mutateWorkload,
  } = useSWR(isManager ? '/analytics/team/workload' : null, () => analyticsApi.getWorkload())

  const {
    data: skillData,
    error: skillError,
    isLoading: skillLoading,
    mutate: mutateSkill,
  } = useSWR(isManager ? '/analytics/team/skill-distribution' : null, () =>
    analyticsApi.getSkillDistribution(),
  )

  const {
    data: myAnalyticsData,
  } = useSWR(!isManager ? '/analytics/me' : null, () => analyticsFullApi.getMyAnalytics())

  const {
    data: myAssignmentsData,
  } = useSWR(!isManager ? '/assignments' : null, () => taskApi.getMyAssignments())

  const team = teamData?.data
  const workload = workloadData?.data ?? []
  const skills = skillData?.data ?? []
  const myAnalytics = myAnalyticsData?.data
  const myAssignments = (Array.isArray(myAssignmentsData?.data)
    ? (myAssignmentsData?.data as Assignment[])
    : (myAssignmentsData?.data as unknown as { content?: Assignment[] })?.content ?? []
  )

  const error = isManager ? (teamError ?? workloadError ?? skillError) : null
  const isLoading = isManager
    ? (teamLoading && !teamData) || (workloadLoading && !workloadData) || (skillLoading && !skillData)
    : false

  const filteredMembers = useMemo(() => {
    const members = team?.members ?? []
    const query = search.trim().toLowerCase()
    if (!query) return members
    return members.filter((member) => {
      const fullName = `${member.firstName} ${member.lastName}`.toLowerCase()
      const matchesName = fullName.includes(query)
      const matchesSkill = member.topSkills.some((skill) =>
        skill.toLowerCase().includes(query),
      )
      return matchesName || matchesSkill
    })
  }, [team, search])

  const handleRetry = () => {
    mutateTeam()
    mutateWorkload()
    mutateSkill()
  }

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load dashboard data.</p>
        <Button onClick={handleRetry}>Try Again</Button>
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
    const pendingAssignments = myAssignments.filter((a) => a.status === 'PENDING')
    const activeAssignments = myAssignments.filter((a) => a.status === 'ACCEPTED' || a.status === 'IN_PROGRESS')
    const completedAssignments = myAssignments.filter((a) => a.status === 'COMPLETED')

    return (
      <div className="space-y-8">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Dashboard</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Overview of your assignments and profile
          </p>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <StatCard
            label="Profile Completeness"
            value={`${Math.round(myAnalytics?.profileCompletenessPct ?? 0)}%`}
            icon={Target}
          />
          <StatCard
            label="Pending Assignments"
            value={pendingAssignments.length}
            icon={Clock}
          />
          <StatCard
            label="Active Assignments"
            value={activeAssignments.length}
            icon={Briefcase}
          />
          <StatCard
            label="Completed"
            value={completedAssignments.length}
            icon={CheckCircle2}
          />
        </div>

        {pendingAssignments.length > 0 && (
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Pending Assignments</CardTitle>
            </CardHeader>
            <CardContent className="space-y-2">
              {pendingAssignments.map((a) => (
                <Link key={a.id} href="/assignments" className="block rounded-md border p-3 transition-colors hover:bg-muted/50">
                  <p className="font-medium">{a.taskTitle}</p>
                  <p className="text-sm text-muted-foreground">Assigned {new Date(a.assignedAt).toLocaleDateString()}</p>
                </Link>
              ))}
            </CardContent>
          </Card>
        )}

        {activeAssignments.length > 0 && (
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Active Assignments</CardTitle>
            </CardHeader>
            <CardContent className="space-y-2">
              {activeAssignments.map((a) => (
                <Link key={a.id} href="/assignments" className="block rounded-md border p-3 transition-colors hover:bg-muted/50">
                  <p className="font-medium">{a.taskTitle}</p>
                  <p className="text-sm text-muted-foreground">Accepted {a.acceptedAt ? new Date(a.acceptedAt).toLocaleDateString() : ''}</p>
                </Link>
              ))}
            </CardContent>
          </Card>
        )}

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-base">
              <TrendingUp className="h-5 w-5 text-accent" />
              My Stats
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">Total Assignments</span>
              <span className="font-semibold tabular-nums">{myAnalytics?.totalAssignments ?? 0}</span>
            </div>
            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">Completed Assignments</span>
              <span className="font-semibold tabular-nums">{myAnalytics?.completedAssignments ?? 0}</span>
            </div>
            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">Recommendation Match Rate</span>
              <span className="font-semibold tabular-nums">{Math.round((myAnalytics?.recommendationMatchRate ?? 0) * 100)}%</span>
            </div>
          </CardContent>
        </Card>
      </div>
    )
  }

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Dashboard</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          Overview of your team and tasks
        </p>
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <StatCard
          label="Team Members"
          value={team?.totalMembers ?? 0}
          icon={Users}
        />
        <StatCard
          label="Active Tasks"
          value={team?.activeTasks ?? 0}
          icon={Briefcase}
        />
        <StatCard
          label="Pending Assignments"
          value={team?.pendingAssignments ?? 0}
          icon={Clock}
        />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <WorkloadChart items={workload} />
        <SkillDistributionChart items={skills} />
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0">
          <CardTitle>Team Directory</CardTitle>
          <div className="relative w-full max-w-xs">
            <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
            <Input
              placeholder="Search by name or skill..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="pl-9"
            />
          </div>
        </CardHeader>
        <CardContent>
          <TeamMemberTable members={filteredMembers} />
        </CardContent>
      </Card>
    </div>
  )
}
