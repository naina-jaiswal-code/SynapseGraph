import Link from 'next/link'
import { Brain, ArrowRight } from 'lucide-react'
import { Button } from '@/components/ui/button'

export default function LandingPage() {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center bg-background px-4">
      <div className="mx-auto max-w-2xl text-center">
        <div className="mb-8 flex items-center justify-center gap-3">
          <Brain className="h-12 w-12 text-accent" />
          <h1 className="text-4xl font-bold tracking-tight">
            Synapse<span className="text-accent">Graph</span>
          </h1>
        </div>

        <p className="mb-2 text-xl text-foreground">
          AI-Powered Engineering Talent Intelligence Platform
        </p>
        <p className="mb-10 max-w-lg text-muted-foreground">
          Match the right developers to the right tasks using AI-driven
          recommendations based on skills, interests, bandwidth, and career goals.
        </p>

        <div className="flex items-center justify-center gap-4">
          <Button asChild size="lg">
            <Link href="/login">
              Login
              <ArrowRight className="ml-2 h-4 w-4" />
            </Link>
          </Button>
          <Button asChild variant="outline" size="lg">
            <Link href="/register">Register</Link>
          </Button>
        </div>
      </div>
    </main>
  )
}
