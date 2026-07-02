'use client'

import useSWR from 'swr'
import Link from 'next/link'
import { useState } from 'react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { ProfileCompletenessWidget } from '@/components/profile/ProfileCompletenessWidget'
import { SkillBadge } from '@/components/profile/SkillBadge'
import { BandwidthBar } from '@/components/profile/BandwidthBar'
import { profileApi, type BandwidthResponse } from '@/lib/api/profile'
import { useAuthStore } from '@/lib/stores/authStore'
import {
  Pencil,
  Plus,
  Briefcase,
  Target,
  Calendar,
  Github,
  Linkedin,
  AlertCircle,
} from 'lucide-react'

export default function ProfilePage() {
  const { user } = useAuthStore()
  const [removingSkill, setRemovingSkill] = useState<string | null>(null)

  const {
    data: profileData,
    error,
    mutate,
  } = useSWR('/profiles/me', () => profileApi.getMyProfile())
  const { data: completenessData } = useSWR('/profiles/me/completeness', () =>
    profileApi.getCompleteness(),
  )
  const { data: bandwidthData } = useSWR('/profiles/me/bandwidth', () =>
    profileApi.getBandwidth(),
  )

  if (error) {
    return (
      <div className="flex flex-col items-center justify-center gap-4 py-20">
        <AlertCircle className="h-12 w-12 text-destructive" />
        <p className="text-muted-foreground">Failed to load profile.</p>
        <Button onClick={() => mutate()}>Try Again</Button>
      </div>
    )
  }

  if (!profileData?.data) {
    return (
      <div className="flex items-center justify-center py-20">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-muted border-t-foreground" />
      </div>
    )
  }

  const profile = profileData.data
  const completenessPct = completenessData?.data?.completenessPct ?? 0
  const bandwidth = bandwidthData?.data as BandwidthResponse | null
  const initials = `${user?.firstName?.[0] ?? ''}${user?.lastName?.[0] ?? ''}`

  const handleRemoveSkill = async (skillId: string) => {
    setRemovingSkill(skillId)
    try {
      await profileApi.removeSkill(skillId)
      toast.success('Skill removed')
      mutate()
    } catch {
      toast.error('Failed to remove skill')
    } finally {
      setRemovingSkill(null)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold">My Profile</h1>
        <Button asChild variant="outline" size="sm">
          <Link href="/profile/edit">
            <Pencil className="mr-2 h-4 w-4" />
            Edit Profile
          </Link>
        </Button>
      </div>

      {/* Profile Header */}
      <Card>
        <CardContent className="pt-6">
          <div className="flex items-start gap-4">
            <Avatar className="h-20 w-20">
              <AvatarFallback className="text-2xl">{initials}</AvatarFallback>
            </Avatar>
            <div className="flex-1 space-y-1">
              <h2 className="text-xl font-semibold">
                {user?.firstName} {user?.lastName}
              </h2>
              {profile.title && (
                <p className="text-muted-foreground">{profile.title}</p>
              )}
              {profile.bio && <p className="text-sm text-muted-foreground">{profile.bio}</p>}
              <div className="flex flex-wrap gap-3 pt-2 text-sm text-muted-foreground">
                {profile.location && <span>{profile.location}</span>}
                {profile.githubUsername && (
                  <a
                    href={`https://github.com/${profile.githubUsername}`}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="flex items-center gap-1 hover:text-foreground"
                  >
                    <Github className="h-4 w-4" />
                    {profile.githubUsername}
                  </a>
                )}
                {profile.linkedinUrl && (
                  <a
                    href={profile.linkedinUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="flex items-center gap-1 hover:text-foreground"
                  >
                    <Linkedin className="h-4 w-4" />
                    LinkedIn
                  </a>
                )}
              </div>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Completeness Widget */}
      <ProfileCompletenessWidget completenessPct={completenessPct} />

      {/* Skills */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle>Skills ({profile.skills?.length ?? 0})</CardTitle>
          <Button asChild variant="ghost" size="sm">
            <Link href="/profile/skills">
              <Plus className="mr-1 h-4 w-4" />
              Manage
            </Link>
          </Button>
        </CardHeader>
        <CardContent>
          {profile.skills && profile.skills.length > 0 ? (
            <div className="flex flex-wrap gap-2">
              {profile.skills.map((skill) => (
                <SkillBadge
                  key={skill.id}
                  skillName={skill.skillName}
                  proficiency={skill.proficiency}
                  onRemove={
                    removingSkill === skill.id
                      ? undefined
                      : () => handleRemoveSkill(skill.id)
                  }
                />
              ))}
            </div>
          ) : (
            <p className="text-sm text-muted-foreground">
              No skills added yet.
            </p>
          )}
        </CardContent>
      </Card>

      {/* Interests */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle>Interests ({profile.interests?.length ?? 0})</CardTitle>
        </CardHeader>
        <CardContent>
          {profile.interests && profile.interests.length > 0 ? (
            <div className="flex flex-wrap gap-2">
              {profile.interests.map((interest, idx) => (
                <Badge key={idx} variant="outline">
                  {interest}
                </Badge>
              ))}
            </div>
          ) : (
            <p className="text-sm text-muted-foreground">
              No interests added yet.
            </p>
          )}
        </CardContent>
      </Card>

      {/* Projects */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle className="flex items-center gap-2">
            <Briefcase className="h-5 w-5" />
            Experience ({profile.projects?.length ?? 0})
          </CardTitle>
          <Button asChild variant="ghost" size="sm">
            <Link href="/profile/projects">
              <Plus className="mr-1 h-4 w-4" />
              Manage
            </Link>
          </Button>
        </CardHeader>
        <CardContent>
          {profile.projects && profile.projects.length > 0 ? (
            <div className="space-y-3">
              {profile.projects.map((project) => (
                <div key={project.id} className="border-l-2 border-border pl-4">
                  <h4 className="font-medium">{project.name}</h4>
                  {project.role && (
                    <p className="text-sm text-muted-foreground">{project.role}</p>
                  )}
                  <p className="text-xs text-muted-foreground">
                    {project.startDate} — {project.endDate ?? 'Present'}
                  </p>
                  {project.outcome && (
                    <p className="mt-1 text-sm">{project.outcome}</p>
                  )}
                </div>
              ))}
            </div>
          ) : (
            <p className="text-sm text-muted-foreground">
              No projects added yet.
            </p>
          )}
        </CardContent>
      </Card>

      {/* Career Goals */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle className="flex items-center gap-2">
            <Target className="h-5 w-5" />
            Career Goals
          </CardTitle>
          <Button asChild variant="ghost" size="sm">
            <Link href="/profile/career-goals">
              <Pencil className="mr-1 h-4 w-4" />
              Edit
            </Link>
          </Button>
        </CardHeader>
        <CardContent>
          {profile.careerGoals && profile.careerGoals.length > 0 ? (
            <div className="space-y-2">
              {profile.careerGoal?.targetRole && (
                <p className="text-sm">
                  <span className="font-medium">Target role:</span>{' '}
                  {profile.careerGoal.targetRole}
                </p>
              )}
              {profile.careerGoal?.desiredSkills &&
                profile.careerGoal.desiredSkills.length > 0 && (
                  <div>
                    <span className="text-sm font-medium">Desired skills:</span>
                    <div className="mt-1 flex flex-wrap gap-1">
                      {profile.careerGoal.desiredSkills.map((s, i) => (
                        <Badge key={i} variant="outline">
                          {s}
                        </Badge>
                      ))}
                    </div>
                  </div>
                )}
            </div>
          ) : (
            <p className="text-sm text-muted-foreground">
              No career goals set yet.
            </p>
          )}
        </CardContent>
      </Card>

      {/* Bandwidth & Availability */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle className="flex items-center gap-2">
            <Calendar className="h-5 w-5" />
            Bandwidth & Availability
          </CardTitle>
          <Button asChild variant="ghost" size="sm">
            <Link href="/profile/availability">
              <Pencil className="mr-1 h-4 w-4" />
              Edit
            </Link>
          </Button>
        </CardHeader>
        <CardContent>
          {bandwidth ? (
            <BandwidthBar pct={bandwidth.currentPct} />
          ) : (
            <p className="text-sm text-muted-foreground">
              Bandwidth not set. Default: 100% available.
            </p>
          )}
          {profile.availabilityWindows &&
            profile.availabilityWindows.length > 0 && (
              <div className="mt-4 space-y-1">
                <p className="text-sm font-medium">Upcoming unavailability:</p>
                {profile.availabilityWindows.map((window) => (
                  <p key={window.id} className="text-sm text-muted-foreground">
                    {window.startDate} — {window.endDate}
                    {window.reason && ` (${window.reason})`}
                  </p>
                ))}
              </div>
            )}
        </CardContent>
      </Card>
    </div>
  )
}
