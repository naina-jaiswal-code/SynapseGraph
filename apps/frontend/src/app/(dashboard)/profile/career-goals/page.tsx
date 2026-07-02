'use client'

import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import useSWR from 'swr'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { Badge } from '@/components/ui/badge'
import { profileApi } from '@/lib/api/profile'
import { ArrowLeft, X } from 'lucide-react'

const goalSchema = z.object({
  targetRole: z.string().max(100).optional(),
  desiredSkills: z.string().optional(),
  growthAreas: z.string().optional(),
  notes: z.string().max(2000).optional(),
})

type GoalFormData = z.infer<typeof goalSchema>

export default function CareerGoalsPage() {
  const router = useRouter()
  const [saving, setSaving] = useState(false)
  const [desiredSkillInput, setDesiredSkillInput] = useState('')
  const [growthAreaInput, setGrowthAreaInput] = useState('')
  const [desiredSkills, setDesiredSkills] = useState<string[]>([])
  const [growthAreas, setGrowthAreas] = useState<string[]>([])

  const { data, mutate } = useSWR('/profiles/me/career-goals', () =>
    profileApi.getCareerGoals(),
  )

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<GoalFormData>({
    resolver: zodResolver(goalSchema),
  })

  useEffect(() => {
    if (data?.data) {
      const goal = data.data
      reset({
        targetRole: goal.targetRole ?? '',
        notes: goal.notes ?? '',
      })
      setDesiredSkills(goal.desiredSkills ?? [])
      setGrowthAreas(goal.growthAreas ?? [])
    }
  }, [data, reset])

  const addDesiredSkill = () => {
    const trimmed = desiredSkillInput.trim()
    if (trimmed && !desiredSkills.includes(trimmed)) {
      setDesiredSkills([...desiredSkills, trimmed])
      setDesiredSkillInput('')
    }
  }

  const removeDesiredSkill = (skill: string) => {
    setDesiredSkills(desiredSkills.filter((s) => s !== skill))
  }

  const addGrowthArea = () => {
    const trimmed = growthAreaInput.trim()
    if (trimmed && !growthAreas.includes(trimmed)) {
      setGrowthAreas([...growthAreas, trimmed])
      setGrowthAreaInput('')
    }
  }

  const removeGrowthArea = (area: string) => {
    setGrowthAreas(growthAreas.filter((a) => a !== area))
  }

  const onSubmit = async (formData: GoalFormData) => {
    setSaving(true)
    try {
      await profileApi.updateCareerGoals({
        targetRole: formData.targetRole || undefined,
        desiredSkills: desiredSkills.length > 0 ? desiredSkills : undefined,
        growthAreas: growthAreas.length > 0 ? growthAreas : undefined,
        notes: formData.notes || undefined,
      })
      toast.success('Career goals updated')
      mutate()
      router.push('/profile')
    } catch {
      toast.error('Failed to update career goals')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => router.push('/profile')}>
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <h1 className="text-2xl font-bold">Career Goals</h1>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Set Your Career Goals</CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
            <div className="space-y-2">
              <Label htmlFor="targetRole">Target Role</Label>
              <Input
                id="targetRole"
                placeholder="Tech Lead, Staff Engineer, etc."
                {...register('targetRole')}
              />
              {errors.targetRole && (
                <p className="text-sm text-destructive">{errors.targetRole.message}</p>
              )}
            </div>

            <div className="space-y-2">
              <Label>Desired Skills to Learn</Label>
              <div className="flex gap-2">
                <Input
                  placeholder="Rust, Kubernetes, etc."
                  value={desiredSkillInput}
                  onChange={(e) => setDesiredSkillInput(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') {
                      e.preventDefault()
                      addDesiredSkill()
                    }
                  }}
                />
                <Button type="button" variant="secondary" onClick={addDesiredSkill}>
                  Add
                </Button>
              </div>
              {desiredSkills.length > 0 && (
                <div className="flex flex-wrap gap-2 pt-2">
                  {desiredSkills.map((skill) => (
                    <Badge key={skill} variant="secondary" className="gap-1">
                      {skill}
                      <button
                        type="button"
                        onClick={() => removeDesiredSkill(skill)}
                        aria-label={`Remove ${skill}`}
                      >
                        <X className="h-3 w-3" />
                      </button>
                    </Badge>
                  ))}
                </div>
              )}
            </div>

            <div className="space-y-2">
              <Label>Growth Areas</Label>
              <div className="flex gap-2">
                <Input
                  placeholder="Leadership, System Design, etc."
                  value={growthAreaInput}
                  onChange={(e) => setGrowthAreaInput(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') {
                      e.preventDefault()
                      addGrowthArea()
                    }
                  }}
                />
                <Button type="button" variant="secondary" onClick={addGrowthArea}>
                  Add
                </Button>
              </div>
              {growthAreas.length > 0 && (
                <div className="flex flex-wrap gap-2 pt-2">
                  {growthAreas.map((area) => (
                    <Badge key={area} variant="outline" className="gap-1">
                      {area}
                      <button
                        type="button"
                        onClick={() => removeGrowthArea(area)}
                        aria-label={`Remove ${area}`}
                      >
                        <X className="h-3 w-3" />
                      </button>
                    </Badge>
                  ))}
                </div>
              )}
            </div>

            <div className="space-y-2">
              <Label htmlFor="notes">Notes</Label>
              <Textarea
                id="notes"
                placeholder="Any additional context about your career aspirations..."
                rows={4}
                {...register('notes')}
              />
            </div>

            <Button type="submit" disabled={saving} className="w-full">
              {saving ? 'Saving...' : 'Save Career Goals'}
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
