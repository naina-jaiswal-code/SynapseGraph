'use client'

import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils/cn'
import type { TeamMemberSummary } from '@/lib/api/analytics'

interface TeamMemberTableProps {
  members: TeamMemberSummary[]
}

function getBandwidthColor(pct: number): string {
  if (pct >= 80) return 'text-success'
  if (pct >= 20) return 'text-warning'
  return 'text-destructive'
}

function AvailabilityBadge({ availability }: { availability: string }) {
  switch (availability) {
    case 'AVAILABLE':
      return (
        <Badge className="border-transparent bg-success/15 text-success hover:bg-success/25">
          Available
        </Badge>
      )
    case 'LOW':
      return (
        <Badge className="border-transparent bg-warning/15 text-warning hover:bg-warning/25">
          Low
        </Badge>
      )
    case 'UNAVAILABLE':
      return (
        <Badge className="border-transparent bg-destructive/15 text-destructive hover:bg-destructive/25">
          Unavailable
        </Badge>
      )
    default:
      return <Badge variant="secondary">{availability}</Badge>
  }
}

export function TeamMemberTable({ members }: TeamMemberTableProps) {
  return (
    <div className="overflow-x-auto rounded-md border">
      <table className="w-full text-sm">
        <thead className="bg-muted/50">
          <tr className="border-b">
            <th className="px-4 py-3 text-left font-medium text-muted-foreground">
              Name
            </th>
            <th className="px-4 py-3 text-left font-medium text-muted-foreground">
              Title
            </th>
            <th className="px-4 py-3 text-left font-medium text-muted-foreground">
              Top Skills
            </th>
            <th className="px-4 py-3 text-left font-medium text-muted-foreground">
              Bandwidth
            </th>
            <th className="px-4 py-3 text-left font-medium text-muted-foreground">
              Completeness
            </th>
            <th className="px-4 py-3 text-left font-medium text-muted-foreground">
              Availability
            </th>
          </tr>
        </thead>
        <tbody>
          {members.length === 0 ? (
            <tr>
              <td
                colSpan={6}
                className="px-4 py-8 text-center text-muted-foreground"
              >
                No team members found.
              </td>
            </tr>
          ) : (
            members.map((member) => {
              const visibleSkills = member.topSkills.slice(0, 3)
              const extraCount = member.topSkills.length - visibleSkills.length
              return (
                <tr
                  key={member.userId}
                  className="border-b transition-colors last:border-0 hover:bg-muted/40"
                >
                  <td className="px-4 py-3 font-medium">
                    {member.firstName} {member.lastName}
                  </td>
                  <td className="px-4 py-3 text-muted-foreground">
                    {member.title}
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex flex-wrap gap-1">
                      {visibleSkills.map((skill, idx) => (
                        <Badge
                          key={idx}
                          variant="secondary"
                          className="font-normal"
                        >
                          {skill}
                        </Badge>
                      ))}
                      {extraCount > 0 ? (
                        <Badge variant="outline" className="font-normal">
                          +{extraCount}
                        </Badge>
                      ) : null}
                    </div>
                  </td>
                  <td
                    className={cn(
                      'px-4 py-3 font-medium tabular-nums',
                      getBandwidthColor(member.bandwidthPct),
                    )}
                  >
                    {member.bandwidthPct}%
                  </td>
                  <td className="px-4 py-3 tabular-nums text-muted-foreground">
                    {member.completenessPct}%
                  </td>
                  <td className="px-4 py-3">
                    <AvailabilityBadge availability={member.availability} />
                  </td>
                </tr>
              )
            })
          )}
        </tbody>
      </table>
    </div>
  )
}
