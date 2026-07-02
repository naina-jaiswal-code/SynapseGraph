import { Users, Briefcase, Clock } from 'lucide-react'
import {
  Card,
  CardHeader,
  CardTitle,
  CardContent,
} from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'

interface StatCard {
  label: string
  value: string
  icon: React.ComponentType<{ className?: string }>
}

const stats: StatCard[] = [
  { label: 'Team Members', value: '12', icon: Users },
  { label: 'Active Tasks', value: '8', icon: Briefcase },
  { label: 'Pending Assignments', value: '3', icon: Clock },
]

export default function DashboardPage() {
  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Dashboard</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          Overview of your team and tasks
        </p>
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        {stats.map((stat) => {
          const Icon = stat.icon
          return (
            <Card key={stat.label}>
              <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                <CardTitle className="text-sm font-medium text-muted-foreground">
                  {stat.label}
                </CardTitle>
                <Icon className="h-4 w-4 text-muted-foreground" />
              </CardHeader>
              <CardContent>
                <div className="text-3xl font-bold">{stat.value}</div>
              </CardContent>
            </Card>
          )
        })}
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Coming Soon</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="flex items-center gap-3">
            <Badge variant="secondary">Coming in Sprint 4</Badge>
            <p className="text-sm text-muted-foreground">
              Workload distribution, skill distribution, and team member tables
              will be available in Sprint 4.
            </p>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}
