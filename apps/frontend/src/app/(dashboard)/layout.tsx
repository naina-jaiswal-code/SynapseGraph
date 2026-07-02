import { Sidebar } from '@/components/layout/Sidebar'
import { Header } from '@/components/layout/Header'
import { ProtectedRoute } from '@/components/auth/ProtectedRoute'

export default function DashboardLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <ProtectedRoute>
      <div className="min-h-screen bg-background">
        <Sidebar />
        <div className="flex flex-col pl-[240px]">
          <Header />
          <main className="flex-1">
            <div className="mx-auto max-w-[1200px] px-6 py-8">{children}</div>
          </main>
        </div>
      </div>
    </ProtectedRoute>
  )
}
