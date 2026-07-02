import { cn } from '@/lib/utils/cn'

interface LoadingStateProps {
  className?: string
  rows?: number
}

export function LoadingState({ className, rows = 3 }: LoadingStateProps) {
  return (
    <div className={cn('space-y-4', className)} aria-busy="true" aria-live="polite">
      {Array.from({ length: rows }).map((_, index) => (
        <div
          key={index}
          className="overflow-hidden rounded-lg border bg-card p-6 shadow-sm"
        >
          <div className="space-y-3">
            <div className="h-4 w-1/3 rounded-md bg-muted">
              <div className="h-full w-full animate-shimmer rounded-md bg-gradient-to-r from-transparent via-white/40 to-transparent" />
            </div>
            <div className="h-3 w-2/3 rounded-md bg-muted">
              <div className="h-full w-full animate-shimmer rounded-md bg-gradient-to-r from-transparent via-white/40 to-transparent" />
            </div>
            <div className="h-3 w-1/2 rounded-md bg-muted">
              <div className="h-full w-full animate-shimmer rounded-md bg-gradient-to-r from-transparent via-white/40 to-transparent" />
            </div>
          </div>
        </div>
      ))}
    </div>
  )
}
