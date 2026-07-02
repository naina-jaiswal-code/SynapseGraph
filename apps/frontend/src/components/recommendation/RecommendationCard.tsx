'use client'

import { Card, CardContent, CardHeader } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { ScoreBadge } from '@/components/recommendation/ScoreBadge'
import { AlertTriangle, Star, UserCheck, X } from 'lucide-react'
import { cn } from '@/lib/utils/cn'
import { useState } from 'react'
import { toast } from 'sonner'
import { taskApi } from '@/lib/api/task'
import type { Recommendation } from '@/lib/types'

interface RecommendationCardProps {
  recommendation: Recommendation
  taskId: string
  onAssign?: (developerId: string, developerName: string) => void
}

const confidenceStyles: Record<string, string> = {
  HIGH: 'bg-success/10 text-success border-success/30',
  MEDIUM: 'bg-warning/10 text-warning border-warning/30',
  LOW: 'bg-destructive/10 text-destructive border-destructive/30',
}

export function RecommendationCard({
  recommendation,
  taskId,
  onAssign,
}: RecommendationCardProps) {
  const [shortlisted, setShortlisted] = useState(
    recommendation.status === 'SHORTLISTED',
  )
  const [submitting, setSubmitting] = useState(false)

  const handleShortlist = async () => {
    setSubmitting(true)
    try {
      await taskApi.shortlistRecommendation(taskId, recommendation.id)
      setShortlisted(true)
      toast.success('Shortlisted')
    } catch {
      toast.error('Failed to shortlist')
    } finally {
      setSubmitting(false)
    }
  }

  const handleFeedback = async (feedbackType: 'ACCEPTED' | 'REJECTED' | 'OVERRIDDEN') => {
    setSubmitting(true)
    try {
      await taskApi.submitFeedback(taskId, recommendation.id, { feedbackType })
      toast.success(`Feedback: ${feedbackType}`)
    } catch {
      toast.error('Failed to submit feedback')
    } finally {
      setSubmitting(false)
    }
  }

  const scores = recommendation.dimensionScores ?? {}

  return (
    <Card className={cn(shortlisted && 'border-accent ring-1 ring-accent/30')}>
      <CardHeader className="flex flex-row items-start justify-between space-y-0">
        <div className="flex items-center gap-3">
          <span className="flex h-10 w-10 items-center justify-center rounded-full bg-muted text-lg font-bold">
            #{recommendation.rank}
          </span>
          <div>
            <p className="font-semibold">{recommendation.developerName}</p>
            {recommendation.developerTitle && (
              <p className="text-sm text-muted-foreground">
                {recommendation.developerTitle}
              </p>
            )}
          </div>
        </div>
        <div className="text-right">
          <div className="text-2xl font-bold">
            {Math.round(recommendation.compositeScore)}
            <span className="text-sm text-muted-foreground">/100</span>
          </div>
          <Badge
            variant="outline"
            className={cn('mt-1', confidenceStyles[recommendation.confidence])}
          >
            {recommendation.confidence}
          </Badge>
        </div>
      </CardHeader>
      <CardContent className="space-y-4">
        {/* Score breakdown */}
        <div className="grid grid-cols-2 gap-x-4 gap-y-2 sm:grid-cols-3">
          <ScoreBadge label="Skill Match" score={scores.skillMatch ?? 0} />
          <ScoreBadge
            label="Experience"
            score={scores.experienceRelevance ?? 0}
          />
          <ScoreBadge
            label="Interest"
            score={scores.interestAlignment ?? 0}
          />
          <ScoreBadge
            label="Bandwidth"
            score={scores.bandwidthAvailability ?? 0}
          />
          <ScoreBadge
            label="Career Goal"
            score={scores.careerGoalAlignment ?? 0}
          />
          <ScoreBadge
            label="History"
            score={scores.historicalPerformance ?? 0}
          />
        </div>

        {/* AI Explanation */}
        {recommendation.explanation && (
          <div className="rounded-md bg-muted/50 p-3">
            <p className="text-sm">{recommendation.explanation}</p>
          </div>
        )}

        {/* Potential Concerns */}
        {recommendation.potentialConcerns && (
          <div className="flex items-start gap-2 rounded-md border border-warning/30 bg-warning/10 p-3">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-warning" />
            <p className="text-sm text-warning-foreground">
              {recommendation.potentialConcerns}
            </p>
          </div>
        )}

        {/* Actions */}
        <div className="flex flex-wrap gap-2">
          {!shortlisted && (
            <Button
              variant="outline"
              size="sm"
              onClick={handleShortlist}
              disabled={submitting}
            >
              <Star className="mr-1 h-4 w-4" />
              Shortlist
            </Button>
          )}
          {onAssign && (
            <Button
              size="sm"
              onClick={() =>
                onAssign(recommendation.developerId, recommendation.developerName)
              }
            >
              <UserCheck className="mr-1 h-4 w-4" />
              Assign
            </Button>
          )}
          <Button
            variant="ghost"
            size="sm"
            onClick={() => handleFeedback('ACCEPTED')}
            disabled={submitting}
          >
            Accept
          </Button>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => handleFeedback('REJECTED')}
            disabled={submitting}
          >
            <X className="mr-1 h-4 w-4" />
            Reject
          </Button>
        </div>
      </CardContent>
    </Card>
  )
}
