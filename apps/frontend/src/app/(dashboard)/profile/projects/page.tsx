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
import { Textarea } from '@/components/ui/textarea'
import { profileApi } from '@/lib/api/profile'
import { ArrowLeft, Plus, Trash2 } from 'lucide-react'

const projectSchema = z.object({
  name: z.string().min(1, 'Project name is required').max(200),
  description: z.string().max(2000).optional(),
  role: z.string().max(100).optional(),
  startDate: z.string().min(1, 'Start date is required'),
  endDate: z.string().optional(),
  outcome: z.string().max(1000).optional(),
})

type ProjectFormData = z.infer<typeof projectSchema>

export default function ProjectsPage() {
  const router = useRouter()
  const [adding, setAdding] = useState(false)

  const { data: projectsData, mutate } = useSWR('/profiles/me/projects', () =>
    profileApi.getMyProjects(),
  )

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ProjectFormData>({
    resolver: zodResolver(projectSchema),
  })

  const projects = projectsData?.data ?? []

  const onAdd = async (formData: ProjectFormData) => {
    setAdding(true)
    try {
      await profileApi.addProject({
        name: formData.name,
        description: formData.description || undefined,
        role: formData.role || undefined,
        startDate: formData.startDate,
        endDate: formData.endDate || undefined,
        outcome: formData.outcome || undefined,
      })
      toast.success('Project added')
      reset()
      mutate()
    } catch {
      toast.error('Failed to add project')
    } finally {
      setAdding(false)
    }
  }

  const handleRemove = async (id: string) => {
    try {
      await profileApi.removeProject(id)
      toast.success('Project removed')
      mutate()
    } catch {
      toast.error('Failed to remove project')
    }
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => router.push('/profile')}>
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <h1 className="text-2xl font-bold">Manage Projects</h1>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Current Projects ({projects.length})</CardTitle>
        </CardHeader>
        <CardContent>
          {projects.length > 0 ? (
            <div className="space-y-3">
              {projects.map((project) => (
                <div
                  key={project.id}
                  className="flex items-start justify-between border-l-2 border-border pl-4"
                >
                  <div>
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
                  <Button
                    variant="ghost"
                    size="icon"
                    onClick={() => handleRemove(project.id)}
                  >
                    <Trash2 className="h-4 w-4 text-destructive" />
                  </Button>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-sm text-muted-foreground">No projects added yet.</p>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Add Project</CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit(onAdd)} className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="name">Project Name</Label>
              <Input id="name" placeholder="Service Mesh Migration" {...register('name')} />
              {errors.name && (
                <p className="text-sm text-destructive">{errors.name.message}</p>
              )}
            </div>

            <div className="space-y-2">
              <Label htmlFor="description">Description</Label>
              <Textarea
                id="description"
                placeholder="Brief description of the project..."
                rows={3}
                {...register('description')}
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="role">Your Role</Label>
              <Input id="role" placeholder="Lead Engineer" {...register('role')} />
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label htmlFor="startDate">Start Date</Label>
                <Input id="startDate" type="date" {...register('startDate')} />
                {errors.startDate && (
                  <p className="text-sm text-destructive">{errors.startDate.message}</p>
                )}
              </div>
              <div className="space-y-2">
                <Label htmlFor="endDate">End Date</Label>
                <Input id="endDate" type="date" {...register('endDate')} />
              </div>
            </div>

            <div className="space-y-2">
              <Label htmlFor="outcome">Outcome / Impact</Label>
              <Textarea
                id="outcome"
                placeholder="What was the result?"
                rows={2}
                {...register('outcome')}
              />
            </div>

            <Button type="submit" disabled={adding} className="w-full">
              <Plus className="mr-2 h-4 w-4" />
              {adding ? 'Adding...' : 'Add Project'}
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
