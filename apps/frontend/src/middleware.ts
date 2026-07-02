// Middleware is currently a pass-through.
// Auth tokens are stored in localStorage via Zustand persist, which is not
// accessible from Next.js middleware (server-side). Client-side route
// protection is handled by the ProtectedRoute component instead.
// In the future, if we move to httpOnly cookie-based auth, this middleware
// can check the cookie and redirect unauthenticated users.

import { NextResponse } from 'next/server'
import type { NextRequest } from 'next/server'

export function middleware(_request: NextRequest) {
  return NextResponse.next()
}

export const config = {
  matcher: [],
}
