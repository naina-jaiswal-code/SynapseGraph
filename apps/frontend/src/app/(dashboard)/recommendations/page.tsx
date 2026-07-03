'use client'

import useSWR from 'swr'
import Link from 'next/link'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Sparkles, AlertCircle } from 'lucide-react'
import { taskApi } from '@/lib/api/task'
import type { Task } from '@/lib/types'

export default function RecommendationsPage() {
  const { data, error } = useSWR('/tasks', () => taskApi.getTasks())

  if (error) {
    return (
      <div className="flex flex-col items-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load recommendations.</p>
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
  const tasksWithRecs = tasks.filter(
    (t) => t.recommendationStatus === 'GENERATED' || t.recommendationStatus === 'COMPLETED' || t.recommendationStatus === 'SHORTLISTED'
  )

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Recommendations</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          AI-generated developer recommendations for your tasks
        </p>
      </div>

      {tasksWithRecs.length === 0 ? (
        <Card>
          <CardContent className="py-12 text-center">
            <Sparkles className="mx-auto mb-3 h-10 w-10 text-muted-foreground" />
            <p className="text-muted-foreground">
              No recommendations yet. Create a task and generate recommendations to see AI-matched developers.
            </p>
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-3">
          {tasksWithRecs.map((task) => (
            <Link key={task.id} href={`/tasks/${task.id}/recommendations`}>
              <Card className="transition-colors hover:bg-muted/50">
                <CardHeader className="flex flex-row items-center justify-between space-y-0">
                  <CardTitle className="text-base">{task.title}</CardTitle>
                  <Badge variant="outline">{task.recommendationStatus.replace(/_/g, ' ').toLowerCase()}</Badge>
                </CardHeader>
                <CardContent>
                  <p className="line-clamp-2 text-sm text-muted-foreground">
                    {task.description}
                  </p>
                </CardContent>
              </Card>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
