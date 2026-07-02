'use client'

import { useState } from 'react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { Select } from '@/components/ui/select'
import { taskApi } from '@/lib/api/task'
import { X } from 'lucide-react'

interface FeedbackDialogProps {
  open: boolean
  onClose: () => void
  taskId: string
  recommendationId: string
}

export function FeedbackDialog({
  open,
  onClose,
  taskId,
  recommendationId,
}: FeedbackDialogProps) {
  const [feedbackType, setFeedbackType] = useState('ACCEPTED')
  const [reason, setReason] = useState('')
  const [overrideDeveloperId, setOverrideDeveloperId] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (!open) return null

  const handleSubmit = async () => {
    setSubmitting(true)
    try {
      await taskApi.submitFeedback(taskId, recommendationId, {
        feedbackType: feedbackType as 'ACCEPTED' | 'REJECTED' | 'OVERRIDDEN',
        reason: reason || undefined,
        overrideDeveloperId:
          feedbackType === 'OVERRIDDEN' && overrideDeveloperId
            ? overrideDeveloperId
            : undefined,
      })
      toast.success('Feedback submitted')
      onClose()
    } catch {
      toast.error('Failed to submit feedback')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div className="w-full max-w-md rounded-lg bg-background p-6 shadow-lg">
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-semibold">Provide Feedback</h3>
          <button onClick={onClose} aria-label="Close">
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="space-y-4">
          <div className="space-y-2">
            <Label>Feedback Type</Label>
            <Select
              value={feedbackType}
              onChange={(e) => setFeedbackType(e.target.value)}
            >
              <option value="ACCEPTED">Accepted</option>
              <option value="REJECTED">Rejected</option>
              <option value="OVERRIDDEN">Overridden (chose different developer)</option>
            </Select>
          </div>

          {feedbackType === 'OVERRIDDEN' && (
            <div className="space-y-2">
              <Label htmlFor="overrideDeveloperId">Override Developer ID</Label>
              <Input
                id="overrideDeveloperId"
                placeholder="UUID of chosen developer"
                value={overrideDeveloperId}
                onChange={(e) => setOverrideDeveloperId(e.target.value)}
              />
            </div>
          )}

          <div className="space-y-2">
            <Label htmlFor="reason">Reason (optional)</Label>
            <Textarea
              id="reason"
              placeholder="Why did you accept/reject this recommendation?"
              rows={3}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
          </div>

          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={onClose}>
              Cancel
            </Button>
            <Button onClick={handleSubmit} disabled={submitting}>
              {submitting ? 'Submitting...' : 'Submit'}
            </Button>
          </div>
        </div>
      </div>
    </div>
  )
}
