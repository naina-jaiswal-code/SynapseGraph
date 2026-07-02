'use client'

import { useState } from 'react'
import { useParams, useRouter } from 'next/navigation'
import useSWR from 'swr'
import { toast } from 'sonner'
import {
  ArrowLeft,
  CheckCircle2,
  XCircle,
  Clock,
  Loader2,
  AlertCircle,
  X,
  Star,
} from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Textarea } from '@/components/ui/textarea'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { taskApi } from '@/lib/api/task'
import type { Assignment } from '@/lib/types'

const statusStyles: Record<string, string> = {
  PENDING: 'bg-amber-100 text-amber-700',
  ACCEPTED: 'bg-green-100 text-green-700',
  DECLINED: 'bg-red-100 text-red-700',
  IN_PROGRESS: 'bg-blue-100 text-blue-700',
  COMPLETED: 'bg-green-100 text-green-700',
  CANCELLED: 'bg-gray-100 text-gray-700',
}

function formatDate(iso: string | null): string {
  if (!iso) return ''
  return new Date(iso).toLocaleDateString(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  })
}

export default function TaskAssignmentsPage() {
  const params = useParams()
  const router = useRouter()
  const taskId = params.id as string

  const [completing, setCompleting] = useState<{
    id: string
    developerName: string
  } | null>(null)
  const [outcome, setOutcome] = useState('')
  const [rating, setRating] = useState<number>(5)
  const [cancellingId, setCancellingId] = useState<string | null>(null)
  const [cancelReason, setCancelReason] = useState('')
  const [actionLoading, setActionLoading] = useState<string | null>(null)

  const {
    data,
    error,
    isLoading,
    mutate,
  } = useSWR(`/tasks/${taskId}/assignments`, () =>
    taskApi.getAssignments(taskId),
  )

  const assignments = (data?.data ?? []) as Assignment[]

  const handleComplete = async () => {
    if (!completing) return
    const clamped = Math.max(1, Math.min(5, rating))
    setActionLoading(completing.id)
    try {
      await taskApi.completeAssignment(
        taskId,
        completing.id,
        outcome || undefined,
        clamped,
      )
      toast.success('Assignment marked complete')
      setCompleting(null)
      setOutcome('')
      setRating(5)
      mutate()
    } catch {
      toast.error('Failed to complete assignment')
    } finally {
      setActionLoading(null)
    }
  }

  const handleCancel = async (assignmentId: string) => {
    setActionLoading(assignmentId)
    try {
      await taskApi.cancelAssignment(
        taskId,
        assignmentId,
        cancelReason || 'Cancelled by manager',
      )
      toast.success('Assignment cancelled')
      setCancellingId(null)
      setCancelReason('')
      mutate()
    } catch {
      toast.error('Failed to cancel assignment')
    } finally {
      setActionLoading(null)
    }
  }

  if (error) {
    return (
      <div className="flex flex-col items-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load assignments.</p>
        <Button onClick={() => mutate()}>Try Again</Button>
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
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <Button
          variant="ghost"
          size="icon"
          onClick={() => router.push(`/tasks/${taskId}`)}
        >
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <h1 className="text-2xl font-bold tracking-tight">Assignments</h1>
      </div>

      {assignments.length === 0 ? (
        <Card>
          <CardContent className="py-12 text-center">
            <p className="text-muted-foreground">
              No assignments for this task yet.
            </p>
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-4">
          {assignments.map((assignment) => {
            const isActive =
              assignment.status === 'ACCEPTED' ||
              assignment.status === 'IN_PROGRESS'
            const ratingValue = assignment.performanceRating
            return (
              <Card key={assignment.id}>
                <CardContent className="py-4">
                  <div className="flex flex-wrap items-start justify-between gap-4">
                    <div className="min-w-0 flex-1 space-y-1">
                      <div className="flex items-center gap-2">
                        <p className="font-medium">{assignment.developerName}</p>
                        <Badge
                          className={statusStyles[assignment.status] ?? ''}
                        >
                          {assignment.status.replace(/_/g, ' ')}
                        </Badge>
                      </div>
                      <div className="flex flex-wrap gap-x-4 gap-y-1 text-sm text-muted-foreground">
                        <span>Allocation: {assignment.allocationPct}%</span>
                        <span>Assigned: {formatDate(assignment.assignedAt)}</span>
                        {assignment.acceptedAt && (
                          <span>Accepted: {formatDate(assignment.acceptedAt)}</span>
                        )}
                        {assignment.completedAt && (
                          <span>
                            Completed: {formatDate(assignment.completedAt)}
                          </span>
                        )}
                      </div>
                      {assignment.message && (
                        <p className="pt-1 text-sm text-muted-foreground">
                          {assignment.message}
                        </p>
                      )}
                      {assignment.outcomeSummary && (
                        <p className="pt-1 text-sm">
                          <span className="font-medium">Outcome:</span>{' '}
                          {assignment.outcomeSummary}
                        </p>
                      )}
                      {ratingValue != null && (
                        <div className="flex items-center gap-1 pt-1">
                          <span className="text-sm text-muted-foreground">
                            Rating:
                          </span>
                          {Array.from({ length: 5 }).map((_, i) => (
                            <Star
                              key={i}
                              className={
                                i < ratingValue
                                  ? 'h-4 w-4 fill-amber-400 text-amber-400'
                                  : 'h-4 w-4 text-muted-foreground'
                              }
                            />
                          ))}
                        </div>
                      )}
                    </div>

                    <div className="flex shrink-0 flex-col items-end gap-2">
                      {assignment.status === 'PENDING' && (
                        <p className="flex items-center gap-1 text-sm text-muted-foreground">
                          <Clock className="h-4 w-4" />
                          Waiting for developer response
                        </p>
                      )}

                      {isActive && cancellingId !== assignment.id && (
                        <div className="flex gap-2">
                          <Button
                            size="sm"
                            onClick={() =>
                              setCompleting({
                                id: assignment.id,
                                developerName: assignment.developerName,
                              })
                            }
                            disabled={actionLoading === assignment.id}
                          >
                            <CheckCircle2 className="mr-1 h-4 w-4" />
                            Complete
                          </Button>
                          <Button
                            variant="outline"
                            size="sm"
                            onClick={() => setCancellingId(assignment.id)}
                            disabled={actionLoading === assignment.id}
                          >
                            <XCircle className="mr-1 h-4 w-4" />
                            Cancel
                          </Button>
                        </div>
                      )}

                      {isActive && cancellingId === assignment.id && (
                        <div className="w-full max-w-xs space-y-2">
                          <Label htmlFor={`cancel-${assignment.id}`}>
                            Reason for cancellation
                          </Label>
                          <Textarea
                            id={`cancel-${assignment.id}`}
                            rows={2}
                            placeholder="Reason..."
                            value={cancelReason}
                            onChange={(e) => setCancelReason(e.target.value)}
                          />
                          <div className="flex gap-2">
                            <Button
                              size="sm"
                              variant="destructive"
                              onClick={() => handleCancel(assignment.id)}
                              disabled={actionLoading === assignment.id}
                            >
                              Confirm Cancel
                            </Button>
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={() => {
                                setCancellingId(null)
                                setCancelReason('')
                              }}
                            >
                              Back
                            </Button>
                          </div>
                        </div>
                      )}
                    </div>
                  </div>
                </CardContent>
              </Card>
            )
          })}
        </div>
      )}

      {completing && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
          <div className="w-full max-w-md rounded-lg bg-card p-6 shadow-lg">
            <div className="mb-4 flex items-center justify-between">
              <h3 className="text-lg font-semibold">Complete Assignment</h3>
              <button
                type="button"
                onClick={() => {
                  setCompleting(null)
                  setOutcome('')
                  setRating(5)
                }}
                aria-label="Close"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="space-y-4">
              <p className="text-sm text-muted-foreground">
                Marking assignment for{' '}
                <span className="font-medium text-foreground">
                  {completing.developerName}
                </span>{' '}
                as complete.
              </p>

              <div className="space-y-2">
                <Label htmlFor="outcome">Outcome summary (optional)</Label>
                <Textarea
                  id="outcome"
                  rows={3}
                  placeholder="Describe the outcome of this assignment..."
                  value={outcome}
                  onChange={(e) => setOutcome(e.target.value)}
                />
              </div>

              <div className="space-y-2">
                <Label htmlFor="rating">Performance rating (1-5)</Label>
                <Input
                  id="rating"
                  type="number"
                  min={1}
                  max={5}
                  value={rating}
                  onChange={(e) => setRating(Number(e.target.value))}
                />
              </div>

              <div className="flex justify-end gap-2">
                <Button
                  variant="outline"
                  onClick={() => {
                    setCompleting(null)
                    setOutcome('')
                    setRating(5)
                  }}
                >
                  Cancel
                </Button>
                <Button
                  onClick={handleComplete}
                  disabled={actionLoading === completing.id}
                >
                  {actionLoading === completing.id ? 'Saving...' : 'Mark Complete'}
                </Button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
