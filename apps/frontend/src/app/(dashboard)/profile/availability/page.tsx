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
import { BandwidthBar } from '@/components/profile/BandwidthBar'
import { profileApi, type BandwidthResponse } from '@/lib/api/profile'
import { ArrowLeft, Trash2 } from 'lucide-react'

const bandwidthSchema = z.object({
  currentPct: z.string().min(1, 'Required'),
  autoCalculated: z.boolean().default(false),
})

const availabilitySchema = z.object({
  startDate: z.string().min(1, 'Start date is required'),
  endDate: z.string().min(1, 'End date is required'),
  reason: z.string().max(255).optional(),
})

type BandwidthFormData = z.infer<typeof bandwidthSchema>
type AvailabilityFormData = z.infer<typeof availabilitySchema>

export default function AvailabilityPage() {
  const router = useRouter()
  const [savingBandwidth, setSavingBandwidth] = useState(false)
  const [addingWindow, setAddingWindow] = useState(false)

  const { data: bandwidthData, mutate: mutateBandwidth } = useSWR(
    '/profiles/me/bandwidth',
    () => profileApi.getBandwidth(),
  )
  const { data: windowsData, mutate: mutateWindows } = useSWR(
    '/profiles/me/availability',
    () => profileApi.getAvailabilityWindows(),
  )

  const bandwidth = bandwidthData?.data as BandwidthResponse | null
  const windows = windowsData?.data ?? []

  const {
    register: registerBw,
    handleSubmit: handleBwSubmit,
    reset: resetBw,
    formState: { errors: bwErrors },
  } = useForm<BandwidthFormData>({
    resolver: zodResolver(bandwidthSchema),
    defaultValues: { currentPct: String(bandwidth?.currentPct ?? 100), autoCalculated: false },
  })

  const {
    register: registerAv,
    handleSubmit: handleAvSubmit,
    reset: resetAv,
    formState: { errors: avErrors },
  } = useForm<AvailabilityFormData>({
    resolver: zodResolver(availabilitySchema),
  })

  const onBandwidthSave = async (formData: BandwidthFormData) => {
    setSavingBandwidth(true)
    try {
      await profileApi.setBandwidth({
        currentPct: parseFloat(formData.currentPct),
        autoCalculated: formData.autoCalculated,
      })
      toast.success('Bandwidth updated')
      mutateBandwidth()
    } catch {
      toast.error('Failed to update bandwidth')
    } finally {
      setSavingBandwidth(false)
    }
  }

  const onAvailabilityAdd = async (formData: AvailabilityFormData) => {
    setAddingWindow(true)
    try {
      await profileApi.addAvailabilityWindow({
        startDate: formData.startDate,
        endDate: formData.endDate,
        reason: formData.reason || undefined,
      })
      toast.success('Availability window added')
      resetAv()
      mutateWindows()
    } catch {
      toast.error('Failed to add availability window')
    } finally {
      setAddingWindow(false)
    }
  }

  const handleRemoveWindow = async (id: string) => {
    try {
      await profileApi.removeAvailabilityWindow(id)
      toast.success('Availability window removed')
      mutateWindows()
    } catch {
      toast.error('Failed to remove')
    }
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => router.push('/profile')}>
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <h1 className="text-2xl font-bold">Bandwidth & Availability</h1>
      </div>

      {bandwidth && (
        <Card>
          <CardHeader>
            <CardTitle>Current Bandwidth</CardTitle>
          </CardHeader>
          <CardContent>
            <BandwidthBar pct={bandwidth.currentPct} />
          </CardContent>
        </Card>
      )}

      <Card>
        <CardHeader>
          <CardTitle>Set Bandwidth</CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleBwSubmit(onBandwidthSave)} className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="currentPct">Available Capacity (%)</Label>
              <Input
                id="currentPct"
                type="number"
                min="0"
                max="100"
                step="5"
                {...registerBw('currentPct')}
              />
              {bwErrors.currentPct && (
                <p className="text-sm text-destructive">{bwErrors.currentPct.message}</p>
              )}
            </div>

            <div className="flex items-center gap-2">
              <input
                type="checkbox"
                id="autoCalculated"
                {...registerBw('autoCalculated')}
                className="h-4 w-4 rounded border-input"
              />
              <Label htmlFor="autoCalculated">Auto-calculate from active assignments</Label>
            </div>

            <Button type="submit" disabled={savingBandwidth} className="w-full">
              {savingBandwidth ? 'Saving...' : 'Save Bandwidth'}
            </Button>
          </form>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Availability Windows ({windows.length})</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          {windows.length > 0 && (
            <div className="space-y-2">
              {windows.map((window) => (
                <div
                  key={window.id}
                  className="flex items-center justify-between rounded-md border p-3"
                >
                  <div>
                    <p className="text-sm font-medium">
                      {window.startDate} — {window.endDate}
                    </p>
                    {window.reason && (
                      <p className="text-xs text-muted-foreground">{window.reason}</p>
                    )}
                  </div>
                  <Button
                    variant="ghost"
                    size="icon"
                    onClick={() => handleRemoveWindow(window.id)}
                  >
                    <Trash2 className="h-4 w-4 text-destructive" />
                  </Button>
                </div>
              ))}
            </div>
          )}

          <form onSubmit={handleAvSubmit(onAvailabilityAdd)} className="space-y-3 border-t pt-4">
            <p className="text-sm font-medium">Add Unavailability Period</p>
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label htmlFor="startDate">Start Date</Label>
                <Input id="startDate" type="date" {...registerAv('startDate')} />
                {avErrors.startDate && (
                  <p className="text-sm text-destructive">{avErrors.startDate.message}</p>
                )}
              </div>
              <div className="space-y-2">
                <Label htmlFor="endDate">End Date</Label>
                <Input id="endDate" type="date" {...registerAv('endDate')} />
                {avErrors.endDate && (
                  <p className="text-sm text-destructive">{avErrors.endDate.message}</p>
                )}
              </div>
            </div>
            <div className="space-y-2">
              <Label htmlFor="reason">Reason (optional)</Label>
              <Input id="reason" placeholder="PTO, conference, etc." {...registerAv('reason')} />
            </div>
            <Button type="submit" disabled={addingWindow} className="w-full">
              {addingWindow ? 'Adding...' : 'Add Period'}
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
