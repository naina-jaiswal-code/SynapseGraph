'use client'

import { useState, useMemo } from 'react'
import useSWR from 'swr'
import Link from 'next/link'
import { Card, CardContent } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { taskApi } from '@/lib/api/task'
import { useAuthStore } from '@/lib/stores/authStore'
import { Task, TaskStatus, TaskComplexity } from '@/lib/types'
import { cn } from '@/lib/utils/cn'
import {
  KanbanSquare,
  AlertCircle,
  GitBranch,
  FileCode,
  Inbox,
  CircleDot,
  UserCheck,
  Clock,
  CheckCircle2,
  XCircle,
} from 'lucide-react'

const COLUMNS: { status: TaskStatus; label: string; icon: React.ComponentType<{ className?: string }>; color: string }[] = [
  { status: TaskStatus.OPEN, label: 'To Do', icon: CircleDot, color: 'border-t-blue-500' },
  { status: TaskStatus.RECOMMENDATIONS_GENERATED, label: 'AI Scored', icon: KanbanSquare, color: 'border-t-indigo-500' },
  { status: TaskStatus.ASSIGNED, label: 'Assigned', icon: UserCheck, color: 'border-t-purple-500' },
  { status: TaskStatus.IN_PROGRESS, label: 'In Progress', icon: Clock, color: 'border-t-amber-500' },
  { status: TaskStatus.COMPLETED, label: 'Done', icon: CheckCircle2, color: 'border-t-green-500' },
  { status: TaskStatus.CANCELLED, label: 'Cancelled', icon: XCircle, color: 'border-t-gray-400' },
]

const complexityColors: Record<string, string> = {
  LOW: 'bg-green-100 text-green-700 border-green-200',
  MEDIUM: 'bg-yellow-100 text-yellow-700 border-yellow-200',
  HIGH: 'bg-red-100 text-red-700 border-red-200',
}

const sprintIcons: Record<string, React.ComponentType<{ className?: string }>> = {
  JIRA: GitBranch,
  GITHUB: GitBranch,
  CUSTOM: FileCode,
  BACKLOG: Inbox,
}

interface Sprint {
  id: string
  label: string
  source: string
  taskCount: number
}

function getSprints(tasks: Task[]): Sprint[] {
  const sprintMap = new Map<string, Sprint>()

  for (const task of tasks) {
    const source = task.externalSource ?? 'CUSTOM'
    let sprintId: string
    let label: string

    if (source === 'JIRA') {
      sprintId = 'sprint-jira'
      label = 'Sprint 1 — Jira Import'
    } else if (source === 'GITHUB') {
      sprintId = 'sprint-github'
      label = 'Sprint 2 — GitHub Tasks'
    } else {
      sprintId = 'sprint-custom'
      label = 'Sprint 3 — Custom Tasks'
    }

    if (!sprintMap.has(sprintId)) {
      sprintMap.set(sprintId, { id: sprintId, label, source, taskCount: 0 })
    }
    sprintMap.get(sprintId)!.taskCount++
  }

  return [
    { id: 'all', label: 'All Sprints', source: 'ALL', taskCount: tasks.length },
    ...Array.from(sprintMap.values()),
  ]
}

export default function SprintBoardPage() {
  const { user } = useAuthStore()
  const isManager = user?.roles?.some((r) => r === 'MANAGER' || r === 'ADMIN')
  const [selectedSprint, setSelectedSprint] = useState('all')
  const [complexityFilter, setComplexityFilter] = useState<string>('all')

  const { data, error } = useSWR('/tasks', () => taskApi.getTasks())

  const allTasks = useMemo(() => {
    if (!data?.data) return []
    return (
      (data.data as unknown as { content?: Task[] }).content ??
      (Array.isArray(data.data) ? (data.data as unknown as Task[]) : [])
    )
  }, [data])

  const sprints = useMemo(() => getSprints(allTasks), [allTasks])

  const filteredTasks = useMemo(() => {
    return allTasks.filter((task) => {
      if (selectedSprint !== 'all') {
        const source = task.externalSource ?? 'CUSTOM'
        const sprintId =
          source === 'JIRA'
            ? 'sprint-jira'
            : source === 'GITHUB'
              ? 'sprint-github'
              : 'sprint-custom'
        if (sprintId !== selectedSprint) return false
      }
      if (complexityFilter !== 'all' && task.complexity !== complexityFilter) return false
      return true
    })
  }, [allTasks, selectedSprint, complexityFilter])

  const tasksByStatus = useMemo(() => {
    const map: Record<string, Task[]> = {}
    for (const col of COLUMNS) {
      map[col.status] = filteredTasks.filter((t) => t.status === col.status)
    }
    return map
  }, [filteredTasks])

  if (error) {
    return (
      <div className="flex flex-col items-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load tasks.</p>
      </div>
    )
  }

  if (!data?.data) {
    return (
      <div className="flex items-center justify-center py-20">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-muted border-t-foreground" />
      </div>
    )
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <KanbanSquare className="h-7 w-7 text-primary" />
          <div>
            <h1 className="text-2xl font-bold">Sprint Board</h1>
            <p className="text-sm text-muted-foreground">
              {filteredTasks.length} tasks across {sprints.length - 1} sprint{sprints.length - 1 !== 1 ? 's' : ''}
            </p>
          </div>
        </div>
        {isManager && (
          <Button asChild>
            <Link href="/tasks/create">+ New Task</Link>
          </Button>
        )}
      </div>

      {/* Sprint Selector Tabs */}
      <div className="flex flex-wrap gap-2">
        {sprints.map((sprint) => {
          const Icon = sprint.source === 'JIRA' ? GitBranch : sprint.source === 'GITHUB' ? GitBranch : sprint.source === 'CUSTOM' ? FileCode : KanbanSquare
          return (
            <button
              key={sprint.id}
              onClick={() => setSelectedSprint(sprint.id)}
              className={cn(
                'flex items-center gap-2 rounded-lg border px-4 py-2 text-sm font-medium transition-colors',
                selectedSprint === sprint.id
                  ? 'border-primary bg-primary text-primary-foreground'
                  : 'border-border bg-background hover:bg-muted'
              )}
            >
              <Icon className="h-4 w-4" />
              {sprint.label}
              <Badge
                variant={selectedSprint === sprint.id ? 'secondary' : 'outline'}
                className="ml-1"
              >
                {sprint.taskCount}
              </Badge>
            </button>
          )
        })}
      </div>

      {/* Complexity Filter */}
      <div className="flex items-center gap-2">
        <span className="text-sm text-muted-foreground">Complexity:</span>
        {['all', 'LOW', 'MEDIUM', 'HIGH'].map((c) => (
          <button
            key={c}
            onClick={() => setComplexityFilter(c)}
            className={cn(
              'rounded-md px-3 py-1 text-xs font-medium transition-colors',
              complexityFilter === c
                ? 'bg-primary text-primary-foreground'
                : 'bg-muted text-muted-foreground hover:bg-muted/80'
            )}
          >
            {c === 'all' ? 'All' : c}
          </button>
        ))}
      </div>

      {/* Board Columns */}
      <div className="flex gap-4 overflow-x-auto pb-4">
        {COLUMNS.map((col) => {
          const Icon = col.icon
          const tasks = tasksByStatus[col.status] ?? []
          return (
            <div
              key={col.status}
              className={cn(
                'flex min-w-[260px] max-w-[320px] flex-1 flex-col rounded-lg border border-border bg-muted/30 border-t-4',
                col.color
              )}
            >
              {/* Column Header */}
              <div className="flex items-center justify-between px-4 py-3">
                <div className="flex items-center gap-2">
                  <Icon className="h-4 w-4 text-muted-foreground" />
                  <span className="text-sm font-semibold">{col.label}</span>
                </div>
                <Badge variant="secondary" className="text-xs">
                  {tasks.length}
                </Badge>
              </div>

              {/* Column Body */}
              <div className="flex-1 space-y-2 px-2 pb-3">
                {tasks.length === 0 ? (
                  <div className="flex items-center justify-center py-8">
                    <p className="text-xs text-muted-foreground">No tasks</p>
                  </div>
                ) : (
                  tasks.map((task) => (
                    <Link key={task.id} href={`/tasks/${task.id}`}>
                      <Card className="cursor-pointer transition-all hover:shadow-md hover:border-primary/50">
                        <CardContent className="space-y-2 p-3">
                          {/* Task Title */}
                          <p className="text-sm font-medium leading-snug line-clamp-2">
                            {task.title}
                          </p>

                          {/* Badges Row */}
                          <div className="flex flex-wrap items-center gap-1.5">
                            <span
                              className={cn(
                                'rounded border px-1.5 py-0.5 text-[10px] font-medium',
                                complexityColors[task.complexity] ?? ''
                              )}
                            >
                              {task.complexity}
                            </span>
                            {task.externalRef && (
                              <Badge variant="outline" className="text-[10px]">
                                {task.externalRef}
                              </Badge>
                            )}
                            {task.requirements.length > 0 && (
                              <Badge variant="secondary" className="text-[10px]">
                                {task.requirements.length} skill{task.requirements.length !== 1 ? 's' : ''}
                              </Badge>
                            )}
                          </div>

                          {/* Source Icon */}
                          {task.externalSource && (
                            <div className="flex items-center gap-1 text-[10px] text-muted-foreground">
                              {task.externalSource === 'JIRA' && <GitBranch className="h-3 w-3" />}
                              {task.externalSource === 'GITHUB' && <GitBranch className="h-3 w-3" />}
                              {task.externalSource}
                            </div>
                          )}
                        </CardContent>
                      </Card>
                    </Link>
                  ))
                )}
              </div>
            </div>
          )
        })}
      </div>
    </div>
  )
}
