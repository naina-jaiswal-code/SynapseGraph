import { apiClient } from '@/lib/api/client'
import type { AuthTokens, RegisterResult, User } from '@/lib/types'

interface RegisterRequest {
  email: string
  password: string
  firstName: string
  lastName: string
}

interface LoginRequest {
  email: string
  password: string
}

export const authApi = {
  register: (data: RegisterRequest) =>
    apiClient.post<RegisterResult>('/auth/register', data),

  login: (data: LoginRequest) => apiClient.post<AuthTokens>('/auth/login', data),

  refresh: (refreshToken: string) =>
    apiClient.post<AuthTokens>('/auth/refresh', { refreshToken }),

  logout: (refreshToken: string) =>
    apiClient.post<void>('/auth/logout', { refreshToken }),

  verifyEmail: (token: string) =>
    apiClient.post<void>('/auth/verify-email', { token }),

  resendVerification: (email: string) =>
    apiClient.post<void>('/auth/resend-verification', { email }),

  forgotPassword: (email: string) =>
    apiClient.post<void>('/auth/forgot-password', { email }),

  resetPassword: (token: string, newPassword: string) =>
    apiClient.post<void>('/auth/reset-password', { token, newPassword }),

  changePassword: (currentPassword: string, newPassword: string) =>
    apiClient.post<void>('/auth/change-password', { currentPassword, newPassword }),

  getMe: () => apiClient.get<User>('/auth/me'),
}
