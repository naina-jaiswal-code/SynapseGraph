import { apiClient } from '@/lib/api/client'

export interface NotificationResponse {
  id: string
  type: string
  title: string
  message: string
  read: boolean
  readAt: string | null
  createdAt: string
}

export interface NotificationPreferenceResponse {
  id: string
  type: string
  inAppEnabled: boolean
  emailEnabled: boolean
  dndStart: string | null
  dndEnd: string | null
}

export interface NotificationPreferenceRequest {
  type: string
  inAppEnabled: boolean
  emailEnabled: boolean
  dndStart?: string
  dndEnd?: string
}

export interface NotificationPage {
  data: NotificationResponse[]
  pagination: {
    totalElements: number
    totalPages: number
    page: number
    size: number
  }
}

export const notificationApi = {
  getNotifications: (page = 0, size = 20) =>
    apiClient.get<NotificationPage>(
      `/notifications?page=${page}&size=${size}`,
    ),
  getUnreadCount: () =>
    apiClient.get<{ unreadCount: number }>('/notifications/unread-count'),
  markAsRead: (id: string) => apiClient.put<void>(`/notifications/${id}/read`, {}),
  markAllAsRead: () => apiClient.put<void>('/notifications/read-all', {}),
  archive: (id: string) => apiClient.delete<void>(`/notifications/${id}`),
  getPreferences: () =>
    apiClient.get<NotificationPreferenceResponse[]>('/notifications/preferences'),
  updatePreference: (data: NotificationPreferenceRequest) =>
    apiClient.put<void>('/notifications/preferences', data),
}
