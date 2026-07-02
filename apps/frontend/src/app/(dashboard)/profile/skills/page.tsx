'use client'

import { useState } from 'react'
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
import { Select } from '@/components/ui/select'
import { SkillBadge } from '@/components/profile/SkillBadge'
import { profileApi, type SkillTaxonomyItem } from '@/lib/api/profile'
import { ArrowLeft } from 'lucide-react'

const skillSchema = z.object({
  skillId: z.string().min(1, 'Please select a skill'),
  proficiency: z.string().min(1, 'Please select a proficiency level'),
  yearsExperience: z.string().optional(),
  lastUsedAt: z.string().optional(),
})

type SkillFormData = z.infer<typeof skillSchema>

export default function SkillsPage() {
  const router = useRouter()
  const [adding, setAdding] = useState(false)

  const { data: skillsData, mutate: mutateSkills } = useSWR(
    '/profiles/me/skills',
    () => profileApi.getMySkills(),
  )
  const { data: taxonomyData } = useSWR('/skills', () =>
    profileApi.getSkillsTaxonomy(),
  )

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<SkillFormData>({
    resolver: zodResolver(skillSchema),
  })

  const skills = skillsData?.data ?? []
  const taxonomy = taxonomyData?.data ?? []

  const onAdd = async (formData: SkillFormData) => {
    setAdding(true)
    try {
      await profileApi.addSkill({
        skillId: formData.skillId,
        proficiency: formData.proficiency,
        yearsExperience: formData.yearsExperience
          ? parseFloat(formData.yearsExperience)
          : undefined,
        lastUsedAt: formData.lastUsedAt || undefined,
      })
      toast.success('Skill added')
      reset()
      mutateSkills()
    } catch {
      toast.error('Failed to add skill')
    } finally {
      setAdding(false)
    }
  }

  const handleRemove = async (skillId: string) => {
    try {
      await profileApi.removeSkill(skillId)
      toast.success('Skill removed')
      mutateSkills()
    } catch {
      toast.error('Failed to remove skill')
    }
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => router.push('/profile')}>
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <h1 className="text-2xl font-bold">Manage Skills</h1>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Current Skills ({skills.length})</CardTitle>
        </CardHeader>
        <CardContent>
          {skills.length > 0 ? (
            <div className="flex flex-wrap gap-2">
              {skills.map((skill) => (
                <SkillBadge
                  key={skill.id}
                  skillName={skill.skillName}
                  proficiency={skill.proficiency}
                  onRemove={() => handleRemove(skill.id)}
                />
              ))}
            </div>
          ) : (
            <p className="text-sm text-muted-foreground">No skills added yet.</p>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Add Skill</CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit(onAdd)} className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="skillId">Skill</Label>
              <Select id="skillId" {...register('skillId')}>
                <option value="">Select a skill...</option>
                {taxonomy.map((skill: SkillTaxonomyItem) => (
                  <option key={skill.id} value={skill.id}>
                    {skill.name} {skill.category ? `(${skill.category})` : ''}
                  </option>
                ))}
              </Select>
              {errors.skillId && (
                <p className="text-sm text-destructive">{errors.skillId.message}</p>
              )}
            </div>

            <div className="space-y-2">
              <Label htmlFor="proficiency">Proficiency</Label>
              <Select id="proficiency" {...register('proficiency')}>
                <option value="">Select level...</option>
                <option value="BEGINNER">Beginner</option>
                <option value="INTERMEDIATE">Intermediate</option>
                <option value="ADVANCED">Advanced</option>
                <option value="EXPERT">Expert</option>
              </Select>
              {errors.proficiency && (
                <p className="text-sm text-destructive">{errors.proficiency.message}</p>
              )}
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label htmlFor="yearsExperience">Years of Experience</Label>
                <Input
                  id="yearsExperience"
                  type="number"
                  step="0.1"
                  placeholder="5.0"
                  {...register('yearsExperience')}
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="lastUsedAt">Last Used</Label>
                <Input id="lastUsedAt" type="date" {...register('lastUsedAt')} />
              </div>
            </div>

            <Button type="submit" disabled={adding} className="w-full">
              {adding ? 'Adding...' : 'Add Skill'}
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
