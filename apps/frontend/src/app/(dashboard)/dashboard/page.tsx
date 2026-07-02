'use client'

import { useMemo, useState } from 'react'
import useSWR from 'swr'
import { Users, Briefcase, Clock, AlertCircle, Loader2, Search } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { StatCard } from '@/components/dashboard/StatCard'
import { WorkloadChart } from '@/components/dashboard/WorkloadChart'
import { SkillDistributionChart } from '@/components/dashboard/SkillDistributionChart'
import { TeamMemberTable } from '@/components/dashboard/TeamMemberTable'
import { analyticsApi } from '@/lib/api/analytics'

export default function DashboardPage() {
  const [search, setSearch] = useState('')

  const {
    data: teamData,
    error: teamError,
    isLoading: teamLoading,
    mutate: mutateTeam,
  } = useSWR('/analytics/team', () => analyticsApi.getTeamAnalytics())

  const {
    data: workloadData,
    error: workloadError,
    isLoading: workloadLoading,
    mutate: mutateWorkload,
  } = useSWR('/analytics/team/workload', () => analyticsApi.getWorkload())

  const {
    data: skillData,
    error: skillError,
    isLoading: skillLoading,
    mutate: mutateSkill,
  } = useSWR('/analytics/team/skill-distribution', () =>
    analyticsApi.getSkillDistribution(),
  )

  const team = teamData?.data
  const workload = workloadData?.data ?? []
  const skills = skillData?.data ?? []

  const error = teamError ?? workloadError ?? skillError
  const isLoading =
    (teamLoading && !teamData) ||
    (workloadLoading && !workloadData) ||
    (skillLoading && !skillData)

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
