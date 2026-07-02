'use client'

import { Suspense, useEffect, useState } from 'react'
import Link from 'next/link'
import { useSearchParams } from 'next/navigation'
import { toast } from 'sonner'
import { AlertCircle, CheckCircle2, Loader2, MailCheck, Send } from 'lucide-react'
import {
  Card,
  CardHeader,
  CardTitle,
  CardDescription,
  CardContent,
  CardFooter,
} from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { authApi } from '@/lib/api/auth'
import { ApiError } from '@/lib/api/client'

type VerifyState = 'loading' | 'success' | 'error'

function VerifyEmailContent() {
  const searchParams = useSearchParams()
  const token = searchParams.get('token')
  const [verifyState, setVerifyState] = useState<VerifyState>('loading')
  const [resendEmail, setResendEmail] = useState('')
  const [isResending, setIsResending] = useState(false)

  useEffect(() => {
    if (!token) {
      setVerifyState('error')
      return
    }

    const verify = async () => {
      try {
        await authApi.verifyEmail(token)
        setVerifyState('success')
        toast.success('Email verified successfully!')
      } catch (error) {
        setVerifyState('error')
        if (error instanceof ApiError) {
          toast.error(error.body.detail)
        } else {
          toast.error('An unexpected error occurred')
        }
      }
    }

    void verify()
  }, [token])

  const handleResend = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!resendEmail) return
    setIsResending(true)
    try {
      await authApi.resendVerification(resendEmail)
      toast.success('Verification email sent!')
      setResendEmail('')
    } catch (error) {
      if (error instanceof ApiError) {
        toast.error(error.body.detail)
      } else {
        toast.error('An unexpected error occurred')
      }
    } finally {
      setIsResending(false)
    }
  }

  if (verifyState === 'loading') {
    return (
      <Card>
        <CardHeader className="text-center">
          <div className="mx-auto mb-4">
            <Loader2 className="h-10 w-10 animate-spin text-accent" />
          </div>
          <CardTitle className="text-2xl">Verifying your email</CardTitle>
          <CardDescription>Please wait while we verify your email address.</CardDescription>
        </CardHeader>
      </Card>
    )
  }

  if (verifyState === 'success') {
    return (
      <Card>
        <CardHeader className="text-center">
          <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-accent/10">
            <CheckCircle2 className="h-6 w-6 text-accent" />
          </div>
          <CardTitle className="text-2xl">Email verified</CardTitle>
          <CardDescription>
            Your email has been verified successfully. You can now log in to your
            account.
          </CardDescription>
        </CardHeader>
        <CardFooter className="flex flex-col gap-4">
          <Button asChild className="w-full">
            <Link href="/login">Go to login</Link>
          </Button>
        </CardFooter>
      </Card>
    )
  }

  return (
    <Card>
      <CardHeader className="text-center">
        <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-destructive/10">
          <AlertCircle className="h-6 w-6 text-destructive" />
        </div>
        <CardTitle className="text-2xl">Verification failed</CardTitle>
        <CardDescription>
          The verification link is invalid or has expired. You can request a new
          verification email below.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleResend} className="space-y-4">
          <div className="space-y-2">
            <Label htmlFor="resendEmail">Email</Label>
            <Input
              id="resendEmail"
              type="email"
              placeholder="you@example.com"
              autoComplete="email"
              value={resendEmail}
              onChange={(e) => setResendEmail(e.target.value)}
              required
            />
          </div>
          <Button type="submit" className="w-full" disabled={isResending}>
            {isResending ? (
              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
            ) : (
              <Send className="mr-2 h-4 w-4" />
            )}
            {isResending ? 'Sending...' : 'Resend verification email'}
          </Button>
        </form>
      </CardContent>
      <CardFooter className="flex flex-col gap-4">
        <Button asChild variant="outline" className="w-full">
          <Link href="/login">
            <MailCheck className="mr-2 h-4 w-4" />
            Already verified? Login
          </Link>
        </Button>
      </CardFooter>
    </Card>
  )
}

export default function VerifyEmailPage() {
  return (
    <Suspense
      fallback={
        <div className="flex items-center justify-center">
          <Loader2 className="h-8 w-8 animate-spin text-muted-foreground" />
        </div>
      }
    >
      <VerifyEmailContent />
    </Suspense>
  )
}
