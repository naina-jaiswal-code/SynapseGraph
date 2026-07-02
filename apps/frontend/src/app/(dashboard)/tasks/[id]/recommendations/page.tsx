'use client'

import { useParams, useRouter } from 'next/navigation'
import { useState } from 'react'
import useSWR from 'swr'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { RecommendationCard } from '@/components/recommendation/RecommendationCard'
import { FeedbackDialog } from '@/components/recommendation/FeedbackDialog'
import { taskApi } from '@/lib/api/task'
import { ArrowLeft, Sparkles, RefreshCw, AlertCircle } from 'lucide-react'
import type { Recommendation } from '@/lib/types'

export default function RecommendationsPage() {
  const params = useParams()
  const router = useRouter()
  const taskId = params.id as string
  const [regenerating, setRegenerating] = useState(false)
  const [feedbackOpen, setFeedbackOpen] = useState(false)
  const [assignDialog, setAssignDialog] = useState<{ developerId: string; developerName: string } | null>(null)

  const { data, error, mutate } = useSWR(
    `/tasks/${taskId}/recommendations`,
    () => taskApi.getRecommendations(taskId),
  )

  const recommendations = (data?.data ?? []) as Recommendation[]

  const handleRegenerate = async () => {
    setRegenerating(true)
    try {
      await taskApi.regenerateRecommendations(taskId)
      toast.success('Regenerating recommendations...')
      setTimeout(() => mutate(), 3000)
    } catch {
      toast.error('Failed to regenerate')
    } finally {
      setRegenerating(false)
    }
  }

  const handleAssign = async (developerId: string, developerName: string) => {
    try {
      await taskApi.createAssignment(taskId, { developerId, allocationPct: 100 })
      toast.success(`Assignment request sent to ${developerName}`)
      router.push(`/tasks/${taskId}`)
    } catch {
      toast.error('Failed to create assignment')
    }
  }

  if (error) {
    return (
      <div className="flex flex-col items-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load recommendations.</p>
        <Button onClick={() => mutate()}>Try Again</Button>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-4">
          <Button
            variant="ghost"
            size="icon"
            onClick={() => router.push(`/tasks/${taskId}`)}
          >
            <ArrowLeft className="h-5 w-5" />
          </Button>
          <h1 className="flex items-center gap-2 text-2xl font-bold">
            <Sparkles className="h-6 w-6 text-accent" />
            AI Recommendations
          </h1>
        </div>
        <Button variant="outline" size="sm" onClick={handleRegenerate} disabled={regenerating}>
          <RefreshCw className={`mr-2 h-4 w-4 ${regenerating ? 'animate-spin' : ''}`} />
          {regenerating ? 'Regenerating...' : 'Regenerate'}
        </Button>
      </div>

      {!data?.data && (
        <div className="flex items-center justify-center py-20">
          <div className="h-8 w-8 animate-spin rounded-full border-4 border-muted border-t-foreground" />
        </div>
      )}

      {data?.data && recommendations.length === 0 && (
        <Card>
          <CardContent className="py-12 text-center">
            <Sparkles className="mx-auto mb-4 h-12 w-12 text-accent" />
            <p className="text-muted-foreground">
              No recommendations yet. The AI is analyzing the task...
            </p>
            <p className="mt-2 text-sm text-muted-foreground">
              Recommendations will appear here once the AI engine completes scoring.
            </p>
            <Button onClick={() => mutate()} className="mt-4" variant="outline">
              <RefreshCw className="mr-2 h-4 w-4" />
              Check Again
            </Button>
          </CardContent>
        </Card>
      )}

      {recommendations.length > 0 && (
        <div className="space-y-4">
          {recommendations.map((rec) => (
            <RecommendationCard
              key={rec.id}
              recommendation={rec}
              taskId={taskId}
              onAssign={handleAssign}
            />
          ))}
        </div>
      )}
    </div>
  )
}
