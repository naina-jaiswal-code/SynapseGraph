'use client'

import useSWR from 'swr'
import Link from 'next/link'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { taskApi } from '@/lib/api/task'
import { useAuthStore } from '@/lib/stores/authStore'
import { Plus, AlertCircle } from 'lucide-react'
import type { Task } from '@/lib/types'

const statusStyles: Record<string, string> = {
  OPEN: 'bg-blue-100 text-blue-700',
  RECOMMENDATIONS_GENERATED: 'bg-indigo-100 text-indigo-700',
  ASSIGNED: 'bg-purple-100 text-purple-700',
  IN_PROGRESS: 'bg-amber-100 text-amber-700',
  COMPLETED: 'bg-green-100 text-green-700',
  CANCELLED: 'bg-gray-100 text-gray-700',
}

export default function TasksPage() {
  const { user } = useAuthStore()
  const isManager = user?.roles?.some((r) => r === 'MANAGER' || r === 'ADMIN')

  const { data, error } = useSWR('/tasks', () => taskApi.getTasks())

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

  const tasks = (data.data as unknown as { content?: Task[] }).content ?? (Array.isArray(data.data) ? data.data as unknown as Task[] : [])

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold">Tasks</h1>
        {isManager && (
          <Button asChild>
            <Link href="/tasks/create">
              <Plus className="mr-2 h-4 w-4" />
              Create Task
            </Link>
          </Button>
        )}
      </div>

      {tasks.length === 0 ? (
        <Card>
          <CardContent className="py-12 text-center">
            <p className="text-muted-foreground">No tasks yet.</p>
            {isManager && (
              <Button asChild className="mt-4">
                <Link href="/tasks/create">Create your first task</Link>
              </Button>
            )}
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-3">
          {tasks.map((task: Task) => (
            <Link key={task.id} href={`/tasks/${task.id}`}>
              <Card className="transition-colors hover:bg-muted/50">
                <CardHeader className="flex flex-row items-center justify-between space-y-0">
                  <CardTitle className="text-base">{task.title}</CardTitle>
                  <div className="flex gap-2">
                    {task.complexity && (
                      <Badge variant="outline">{task.complexity}</Badge>
                    )}
                    <Badge className={statusStyles[task.status] ?? ''}>
                      {task.status.replace(/_/g, ' ')}
                    </Badge>
                  </div>
                </CardHeader>
                <CardContent>
                  <p className="line-clamp-2 text-sm text-muted-foreground">
                    {task.description}
                  </p>
                  {task.domain && (
                    <Badge variant="secondary" className="mt-2">
                      {task.domain}
                    </Badge>
                  )}
                </CardContent>
              </Card>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
