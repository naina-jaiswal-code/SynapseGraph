import {
  Card,
  CardHeader,
  CardTitle,
  CardDescription,
  CardContent,
} from '@/components/ui/card'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'

export default function ProfilePage() {
  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">My Profile</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          View and manage your developer profile
        </p>
      </div>

      <Card>
        <CardHeader>
          <div className="flex items-center gap-4">
            <Avatar className="h-16 w-16">
              <AvatarFallback className="bg-primary text-lg font-medium text-primary-foreground">
                SG
              </AvatarFallback>
            </Avatar>
            <div>
              <CardTitle className="text-xl">Your Name</CardTitle>
              <CardDescription>Your Title</CardDescription>
            </div>
          </div>
        </CardHeader>
        <CardContent className="space-y-4">
          <p className="text-sm text-muted-foreground">
            Your bio will appear here once you complete your profile.
          </p>
          <div className="flex items-center gap-3">
            <Badge variant="secondary">Coming in Sprint 3</Badge>
            <Button variant="outline" size="sm" disabled>
              Edit Profile
            </Button>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}
