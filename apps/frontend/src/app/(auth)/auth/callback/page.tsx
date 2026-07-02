'use client'

import { Suspense, useEffect, useState } from 'react'
import { useSearchParams, useRouter } from 'next/navigation'
import Link from 'next/link'
import { useAuthStore } from '@/lib/stores/authStore'
import type { ApiResponse, User } from '@/lib/types'

const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:8080/api/v1'

function CallbackContent() {
  const searchParams = useSearchParams()
  const router = useRouter()
  const setAuth = useAuthStore((state) => state.setAuth)
  const [error, setError] = useState(false)

  useEffect(() => {
    const accessToken = searchParams.get('accessToken')
    const refreshToken = searchParams.get('refreshToken')

    if (!accessToken || !refreshToken) {
      setError(true)
      return
    }

    fetch(`${API_BASE_URL}/auth/me`, {
      headers: { Authorization: `Bearer ${accessToken}` },
    })
      .then((res) => res.json() as Promise<ApiResponse<User>>)
      .then((result) => {
        if (result.success && result.data) {
          setAuth(accessToken, refreshToken, result.data)
          router.push('/dashboard')
        } else {
          setError(true)
        }
      })
      .catch(() => {
        setError(true)
      })
  }, [searchParams, router, setAuth])

  if (error) {
    return (
      <div className="space-y-4 text-center">
        <p className="text-destructive">Authentication failed. No tokens received.</p>
        <Link href="/login" className="text-accent hover:underline">
          Back to login
        </Link>
      </div>
    )
  }

  return (
    <div className="flex items-center justify-center">
      <div className="h-8 w-8 animate-spin rounded-full border-4 border-muted border-t-foreground" />
    </div>
  )
}

export default function CallbackPage() {
  return (
    <Suspense
      fallback={
        <div className="flex items-center justify-center">
          <div className="h-8 w-8 animate-spin rounded-full border-4 border-muted border-t-foreground" />
        </div>
      }
    >
      <CallbackContent />
    </Suspense>
  )
}
