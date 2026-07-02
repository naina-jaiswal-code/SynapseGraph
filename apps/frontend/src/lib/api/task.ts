import { apiClient } from '@/lib/api/client'
import type { Task, Recommendation, Assignment } from '@/lib/types'

export interface TaskRequest {
  title: string
  description: string
  domain?: string
  complexity: string
  startDate?: string
  deadline?: string
  estimatedDurationDays?: number
  requirements: Array<{
    skillId: string
    minProficiency: string
    weight?: number
  }>
}

export interface RecommendationFeedbackRequest {
  feedbackType: 'ACCEPTED' | 'REJECTED' | 'OVERRIDDEN'
  reason?: string
  overrideDeveloperId?: string
}

export interface AssignmentRequest {
  developerId: string
  allocationPct?: number
  message?: string
}

export const taskApi = {
  createTask: (data: TaskRequest) => apiClient.post<Task>('/tasks', data),
  getTasks: (page = 0, size = 20) =>
    apiClient.get<{ data: Task[]; pagination: unknown }>(
      `/tasks?page=${page}&size=${size}`,
    ),
  getTask: (id: string) => apiClient.get<Task>(`/tasks/${id}`),
  updateTask: (id: string, data: TaskRequest) =>
    apiClient.put<Task>(`/tasks/${id}`, data),
  cancelTask: (id: string, reason: string) =>
    apiClient.delete<void>(`/tasks/${id}`),

  getRecommendations: (taskId: string) =>
    apiClient.get<Recommendation[]>(`/tasks/${taskId}/recommendations`),
  regenerateRecommendations: (taskId: string) =>
    apiClient.post<void>(`/tasks/${taskId}/recommendations/regenerate`, {}),
  shortlistRecommendation: (taskId: string, recId: string) =>
    apiClient.post<void>(
      `/tasks/${taskId}/recommendations/${recId}/shortlist`,
      {},
    ),
  submitFeedback: (
    taskId: string,
    recId: string,
    data: RecommendationFeedbackRequest,
  ) =>
    apiClient.post<void>(
      `/tasks/${taskId}/recommendations/${recId}/feedback`,
      data,
    ),

  createAssignment: (taskId: string, data: AssignmentRequest) =>
    apiClient.post<Assignment>(`/tasks/${taskId}/assignments`, data),
  getAssignments: (taskId: string) =>
    apiClient.get<Assignment[]>(`/tasks/${taskId}/assignments`),
  acceptAssignment: (taskId: string, id: string, reason?: string) =>
    apiClient.post<Assignment>(`/tasks/${taskId}/assignments/${id}/accept`, {
      reason,
    }),
  declineAssignment: (taskId: string, id: string, reason: string) =>
    apiClient.post<Assignment>(`/tasks/${taskId}/assignments/${id}/decline`, {
      reason,
    }),
  completeAssignment: (
    taskId: string,
    id: string,
    outcomeSummary?: string,
    performanceRating?: number,
  ) =>
    apiClient.post<Assignment>(
      `/tasks/${taskId}/assignments/${id}/complete`,
      { outcomeSummary, performanceRating },
    ),
  cancelAssignment: (taskId: string, id: string, reason: string) =>
    apiClient.post<Assignment>(
      `/tasks/${taskId}/assignments/${id}/cancel`,
      { reason },
    ),
  getMyAssignments: () => apiClient.get<Assignment[]>('/assignments'),
}
