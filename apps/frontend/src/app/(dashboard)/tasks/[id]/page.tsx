'use client'

import { useParams, useRouter } from 'next/navigation'
import useSWR from 'swr'
import Link from 'next/link'
import { toast } from 'sonner'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { taskApi } from '@/lib/api/task'
import { ArrowLeft, Sparkles, XCircle, Pencil } from 'lucide-react'
import type { Task } from '@/lib/types'

const statusStyles: Record<string, string> = {
  OPEN: 'bg-blue-100 text-blue-700',
  RECOMMENDATIONS_GENERATED: 'bg-indigo-100 text-indigo-700',
  ASSIGNED: 'bg-purple-100 text-purple-700',
  IN_PROGRESS: 'bg-amber-100 text-amber-700',
  COMPLETED: 'bg-green-100 text-green-700',
  CANCELLED: 'bg-gray-100 text-gray-700',
}

export default function TaskDetailPage() {
  const params = useParams()
  const router = useRouter()
  const taskId = params.id as string

  const { data, error } = useSWR(`/tasks/${taskId}`, () => taskApi.getTask(taskId))

  if (error) {
    return (
      <div className="flex flex-col items-center gap-4 py-20">
        <XCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load task.</p>
        <Button onClick={() => router.push('/tasks')}>Back to Tasks</Button>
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

  const task = data.data as Task

  const handleCancel = async () => {
    if (!confirm('Cancel this task?')) return
    try {
      await taskApi.cancelTask(taskId, 'Cancelled by manager')
      toast.success('Task cancelled')
      router.push('/tasks')
    } catch {
      toast.error('Failed to cancel task')
    }
  }

  const canShowRecommendations =
    task.status === 'OPEN' || task.status === 'RECOMMENDATIONS_GENERATED'

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => router.push('/tasks')}>
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <h1 className="flex-1 text-2xl font-bold">{task.title}</h1>
        <Badge className={statusStyles[task.status] ?? ''}>
          {task.status.replace(/_/g, ' ')}
        </Badge>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Task Details</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <p className="text-sm">{task.description}</p>

          <div className="flex flex-wrap gap-4 text-sm text-muted-foreground">
            {task.domain && (
              <span>
                <span className="font-medium">Domain:</span> {task.domain}
              </span>
            )}
            {task.complexity && (
              <span>
                <span className="font-medium">Complexity:</span> {task.complexity}
              </span>
            )}
            {task.startDate && (
              <span>
                <span className="font-medium">Start:</span> {task.startDate}
              </span>
            )}
            {task.deadline && (
              <span>
                <span className="font-medium">Deadline:</span> {task.deadline}
              </span>
            )}
          </div>

          {task.requirements && task.requirements.length > 0 && (
            <div>
              <p className="mb-2 text-sm font-medium">Required Skills:</p>
              <div className="flex flex-wrap gap-2">
                {task.requirements.map((req) => (
                  <Badge key={req.id} variant="secondary">
                    {req.skillName} ({req.minProficiency})
                  </Badge>
                ))}
              </div>
            </div>
          )}
        </CardContent>
      </Card>

      {canShowRecommendations && (
        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <CardTitle className="flex items-center gap-2">
              <Sparkles className="h-5 w-5 text-accent" />
              AI Recommendations
            </CardTitle>
            <Button asChild variant="outline" size="sm">
              <Link href={`/tasks/${taskId}/recommendations`}>
                View Recommendations
              </Link>
            </Button>
          </CardHeader>
        </Card>
      )}

      {task.status !== 'COMPLETED' && task.status !== 'CANCELLED' && (
        <Button variant="outline" onClick={handleCancel}>
          <XCircle className="mr-2 h-4 w-4" />
          Cancel Task
        </Button>
      )}
    </div>
  )
}
