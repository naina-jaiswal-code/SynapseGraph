import { useAuthStore } from '@/lib/stores/authStore'
import type { ApiResponse, AuthTokens, ErrorResponse, PaginatedResponse } from '@/lib/types'

const BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:8081/api/v1'

export class ApiError extends Error {
  status: number
  body: ErrorResponse

  constructor(status: number, body: ErrorResponse) {
    super(body.title ?? 'API Error')
    this.name = 'ApiError'
    this.status = status
    this.body = body
  }
}

type RequestOptions = {
  headers?: Record<string, string>
  signal?: AbortSignal
}

async function request<T>(
  path: string,
  method: string,
  body?: unknown,
  options?: RequestOptions
): Promise<T> {
  const accessToken = useAuthStore.getState().accessToken

  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...options?.headers,
  }

  if (accessToken) {
    headers.Authorization = `Bearer ${accessToken}`
  }

  const response = await fetch(`${BASE_URL}${path}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
    mode: 'cors',
    signal: options?.signal,
  })

  if (response.status === 401) {
    const refreshed = await attemptTokenRefresh()
    if (refreshed) {
      return request<T>(path, method, body, options)
    }
    useAuthStore.getState().clearAuth()
    if (typeof window !== 'undefined') {
      window.location.href = '/login'
    }
    throw new ApiError(401, {
      type: 'about:blank',
      title: 'Unauthorized',
      status: 401,
      detail: 'Session expired. Please log in again.',
      instance: path,
      timestamp: new Date().toISOString(),
    })
  }

  if (!response.ok) {
    const errorBody: ErrorResponse = await response
      .json()
      .catch(() => ({
        type: 'about:blank',
        title: 'Request Failed',
        status: response.status,
        detail: response.statusText,
        instance: path,
        timestamp: new Date().toISOString(),
      }))
    throw new ApiError(response.status, errorBody)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json() as Promise<T>
}

// ─── Token Refresh ──────────────────────────────────────
let refreshPromise: Promise<boolean> | null = null

async function attemptTokenRefresh(): Promise<boolean> {
  const refreshToken = useAuthStore.getState().refreshToken

  if (!refreshToken) {
    return false
  }

  if (refreshPromise) {
    return refreshPromise
  }

  refreshPromise = (async () => {
    try {
      const response = await fetch(`${BASE_URL}/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken }),
      })

      if (!response.ok) {
        return false
      }

      const result: ApiResponse<AuthTokens> = await response.json()

      if (result.success && result.data) {
        useAuthStore
          .getState()
          .setAuth(
            result.data.accessToken,
            result.data.refreshToken,
            result.data.user
          )
        return true
      }

      return false
    } catch {
      return false
    } finally {
      refreshPromise = null
    }
  })()

  return refreshPromise
}

export const apiClient = {
  get<T>(path: string, options?: RequestOptions): Promise<ApiResponse<T>> {
    return request<ApiResponse<T>>(path, 'GET', undefined, options)
  },

  getPaginated<T>(
    path: string,
    options?: RequestOptions
  ): Promise<PaginatedResponse<T>> {
    return request<PaginatedResponse<T>>(path, 'GET', undefined, options)
  },

  post<T>(
    path: string,
    body?: unknown,
    options?: RequestOptions
  ): Promise<ApiResponse<T>> {
    return request<ApiResponse<T>>(path, 'POST', body, options)
  },

  put<T>(
    path: string,
    body?: unknown,
    options?: RequestOptions
  ): Promise<ApiResponse<T>> {
    return request<ApiResponse<T>>(path, 'PUT', body, options)
  },

  patch<T>(
    path: string,
    body?: unknown,
    options?: RequestOptions
  ): Promise<ApiResponse<T>> {
    return request<ApiResponse<T>>(path, 'PATCH', body, options)
  },

  delete<T>(path: string, options?: RequestOptions): Promise<ApiResponse<T>> {
    return request<ApiResponse<T>>(path, 'DELETE', undefined, options)
  },
}
