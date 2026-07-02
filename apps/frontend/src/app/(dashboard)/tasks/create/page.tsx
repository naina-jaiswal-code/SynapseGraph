'use client'

import { useRouter } from 'next/navigation'
import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import useSWR from 'swr'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { Select } from '@/components/ui/select'
import { taskApi } from '@/lib/api/task'
import { profileApi, type SkillTaxonomyItem } from '@/lib/api/profile'
import { ArrowLeft, Plus, Trash2 } from 'lucide-react'

const taskSchema = z.object({
  title: z.string().min(1, 'Title is required').max(200),
  description: z.string().min(1, 'Description is required'),
  domain: z.string().max(100).optional(),
  complexity: z.string().min(1, 'Complexity is required'),
  startDate: z.string().optional(),
  deadline: z.string().optional(),
  estimatedDurationDays: z.string().optional(),
  requirements: z.array(
    z.object({
      skillId: z.string().min(1, 'Select a skill'),
      minProficiency: z.string().min(1, 'Select proficiency'),
      weight: z.string().optional(),
    }),
  ),
})

type TaskFormData = z.infer<typeof taskSchema>

export default function CreateTaskPage() {
  const router = useRouter()
  const { data: taxonomyData } = useSWR('/skills', () =>
    profileApi.getSkillsTaxonomy(),
  )

  const {
    register,
    handleSubmit,
    control,
    formState: { errors, isSubmitting },
  } = useForm<TaskFormData>({
    resolver: zodResolver(taskSchema),
    defaultValues: {
      complexity: 'MEDIUM',
      requirements: [],
    },
  })

  const { fields, append, remove } = useFieldArray({ control, name: 'requirements' })

  const taxonomy = taxonomyData?.data ?? []

  const onSubmit = async (formData: TaskFormData) => {
    try {
      await taskApi.createTask({
        title: formData.title,
        description: formData.description,
        domain: formData.domain || undefined,
        complexity: formData.complexity,
        startDate: formData.startDate || undefined,
        deadline: formData.deadline || undefined,
        estimatedDurationDays: formData.estimatedDurationDays
          ? parseInt(formData.estimatedDurationDays)
          : undefined,
        requirements: formData.requirements.map((r) => ({
          skillId: r.skillId,
          minProficiency: r.minProficiency,
          weight: r.weight ? parseFloat(r.weight) : 1.0,
        })),
      })
      toast.success('Task created. AI recommendations are being generated.')
      router.push('/tasks')
    } catch {
      toast.error('Failed to create task')
    }
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => router.push('/tasks')}>
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <h1 className="text-2xl font-bold">Create Task</h1>
      </div>

      <Card>
        <CardContent>
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="title">Title</Label>
              <Input id="title" placeholder="Build distributed tracing..." {...register('title')} />
              {errors.title && (
                <p className="text-sm text-destructive">{errors.title.message}</p>
              )}
            </div>

            <div className="space-y-2">
              <Label htmlFor="description">Description</Label>
              <Textarea
                id="description"
                placeholder="Detailed description of the task..."
                rows={4}
                {...register('description')}
              />
              {errors.description && (
                <p className="text-sm text-destructive">{errors.description.message}</p>
              )}
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label htmlFor="domain">Domain</Label>
                <Input id="domain" placeholder="Backend" {...register('domain')} />
              </div>
              <div className="space-y-2">
                <Label htmlFor="complexity">Complexity</Label>
                <Select id="complexity" {...register('complexity')}>
                  <option value="LOW">Low</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HIGH">High</option>
                </Select>
              </div>
            </div>

            <div className="grid grid-cols-3 gap-4">
              <div className="space-y-2">
                <Label htmlFor="startDate">Start Date</Label>
                <Input id="startDate" type="date" {...register('startDate')} />
              </div>
              <div className="space-y-2">
                <Label htmlFor="deadline">Deadline</Label>
                <Input id="deadline" type="date" {...register('deadline')} />
              </div>
              <div className="space-y-2">
                <Label htmlFor="estimatedDurationDays">Est. Days</Label>
                <Input
                  id="estimatedDurationDays"
                  type="number"
                  placeholder="45"
                  {...register('estimatedDurationDays')}
                />
              </div>
            </div>

            {/* Requirements */}
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <Label>Required Skills</Label>
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() =>
                    append({ skillId: '', minProficiency: 'INTERMEDIATE', weight: '1.0' })
                  }
                >
                  <Plus className="mr-1 h-4 w-4" />
                  Add Requirement
                </Button>
              </div>

              {fields.map((field, index) => (
                <div key={field.id} className="flex items-end gap-2">
                  <div className="flex-1">
                    <Select {...register(`requirements.${index}.skillId`)}>
                      <option value="">Select skill...</option>
                      {taxonomy.map((skill: SkillTaxonomyItem) => (
                        <option key={skill.id} value={skill.id}>
                          {skill.name}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div className="w-40">
                    <Select {...register(`requirements.${index}.minProficiency`)}>
                      <option value="BEGINNER">Beginner</option>
                      <option value="INTERMEDIATE">Intermediate</option>
                      <option value="ADVANCED">Advanced</option>
                      <option value="EXPERT">Expert</option>
                    </Select>
                  </div>
                  <Button
                    type="button"
                    variant="ghost"
                    size="icon"
                    onClick={() => remove(index)}
                  >
                    <Trash2 className="h-4 w-4 text-destructive" />
                  </Button>
                </div>
              ))}
            </div>

            <Button type="submit" disabled={isSubmitting} className="w-full">
              {isSubmitting ? 'Creating...' : 'Create Task'}
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
