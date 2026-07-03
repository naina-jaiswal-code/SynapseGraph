'use client'

import { useState } from 'react'
import useSWR from 'swr'
import { toast } from 'sonner'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'
import { Label } from '@/components/ui/label'
import { taskApi } from '@/lib/api/task'
import { Check, X, AlertCircle } from 'lucide-react'
import type { Assignment } from '@/lib/types'

const statusStyles: Record<string, string> = {
  PENDING: 'bg-amber-100 text-amber-700',
  ACCEPTED: 'bg-green-100 text-green-700',
  DECLINED: 'bg-red-100 text-red-700',
  IN_PROGRESS: 'bg-blue-100 text-blue-700',
  COMPLETED: 'bg-green-100 text-green-700',
  CANCELLED: 'bg-gray-100 text-gray-700',
}

export default function AssignmentsPage() {
  const [decliningId, setDecliningId] = useState<string | null>(null)
  const [declineReason, setDeclineReason] = useState('')
  const [actionLoading, setActionLoading] = useState<string | null>(null)

  const { data, error, mutate } = useSWR('/assignments', () =>
    taskApi.getMyAssignments(),
  )

  if (error) {
    return (
      <div className="flex flex-col items-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load assignments.</p>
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

  const assignments = (Array.isArray(data.data) ? data.data : (data.data as unknown as { content?: Assignment[] }).content ?? []) as Assignment[]

  const handleAccept = async (taskId: string, assignmentId: string) => {
    setActionLoading(assignmentId)
    try {
      await taskApi.acceptAssignment(taskId, assignmentId)
      toast.success('Assignment accepted')
      mutate()
    } catch {
      toast.error('Failed to accept assignment')
    } finally {
      setActionLoading(null)
    }
  }

  const handleDecline = async (taskId: string, assignmentId: string) => {
    setActionLoading(assignmentId)
    try {
      await taskApi.declineAssignment(taskId, assignmentId, declineReason)
      toast.success('Assignment declined')
      setDecliningId(null)
      setDeclineReason('')
      mutate()
    } catch {
      toast.error('Failed to decline assignment')
    } finally {
      setActionLoading(null)
    }
  }

  const pending = assignments.filter((a) => a.status === 'PENDING')
  const active = assignments.filter(
    (a) => a.status === 'ACCEPTED' || a.status === 'IN_PROGRESS',
  )
  const completed = assignments.filter(
    (a) => a.status === 'COMPLETED' || a.status === 'CANCELLED' || a.status === 'DECLINED',
  )

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">My Assignments</h1>

      {pending.length > 0 && (
        <div className="space-y-3">
          <h2 className="text-lg font-semibold">Pending ({pending.length})</h2>
          {pending.map((assignment) => (
            <Card key={assignment.id}>
              <CardHeader>
                <CardTitle className="text-base">{assignment.taskTitle}</CardTitle>
              </CardHeader>
              <CardContent className="space-y-3">
                {assignment.message && (
                  <p className="text-sm text-muted-foreground">
                    {assignment.message}
                  </p>
                )}
                {decliningId === assignment.id ? (
                  <div className="space-y-3">
                    <div className="space-y-2">
                      <Label htmlFor={`reason-${assignment.id}`}>
                        Reason for declining
                      </Label>
                      <Textarea
                        id={`reason-${assignment.id}`}
                        placeholder="I'm currently at capacity with..."
                        rows={3}
                        value={declineReason}
                        onChange={(e) => setDeclineReason(e.target.value)}
                      />
                    </div>
                    <div className="flex gap-2">
                      <Button
                        size="sm"
                        onClick={() =>
                          handleDecline(assignment.taskId, assignment.id)
                        }
                        disabled={actionLoading === assignment.id || !declineReason}
                      >
                        Confirm Decline
                      </Button>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => {
                          setDecliningId(null)
                          setDeclineReason('')
                        }}
                      >
                        Cancel
                      </Button>
                    </div>
                  </div>
                ) : (
                  <div className="flex gap-2">
                    <Button
                      size="sm"
                      onClick={() =>
                        handleAccept(assignment.taskId, assignment.id)
                      }
                      disabled={actionLoading === assignment.id}
                    >
                      <Check className="mr-1 h-4 w-4" />
                      Accept
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => setDecliningId(assignment.id)}
                      disabled={actionLoading === assignment.id}
                    >
                      <X className="mr-1 h-4 w-4" />
                      Decline
                    </Button>
                  </div>
                )}
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      {active.length > 0 && (
        <div className="space-y-3">
          <h2 className="text-lg font-semibold">Active ({active.length})</h2>
          {active.map((assignment) => (
            <Card key={assignment.id}>
              <CardContent className="flex items-center justify-between py-4">
                <div>
                  <p className="font-medium">{assignment.taskTitle}</p>
                  <p className="text-sm text-muted-foreground">
                    {assignment.assignedAt
                      ? `Assigned ${assignment.assignedAt}`
                      : ''}
                  </p>
                </div>
                <Badge className={statusStyles[assignment.status] ?? ''}>
                  {assignment.status}
                </Badge>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      {completed.length > 0 && (
        <div className="space-y-3">
          <h2 className="text-lg font-semibold">History ({completed.length})</h2>
          {completed.map((assignment) => (
            <Card key={assignment.id}>
              <CardContent className="flex items-center justify-between py-4">
                <div>
                  <p className="font-medium">{assignment.taskTitle}</p>
                  {assignment.declineReason && (
                    <p className="text-sm text-muted-foreground">
                      Declined: {assignment.declineReason}
                    </p>
                  )}
                </div>
                <Badge className={statusStyles[assignment.status] ?? ''}>
                  {assignment.status}
                </Badge>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      {assignments.length === 0 && (
        <Card>
          <CardContent className="py-12 text-center">
            <p className="text-muted-foreground">No assignments yet.</p>
          </CardContent>
        </Card>
      )}
    </div>
  )
}
