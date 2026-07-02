'use client'

import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Check, X, RefreshCw } from 'lucide-react'

interface IntegrationCardProps {
  provider: string
  title: string
  description: string
  icon: React.ReactNode
  connected: boolean
  lastSyncedAt: string | null
  onConnect?: () => void
  onDisconnect?: () => void
  onSync?: () => void
  syncing?: boolean
  children?: React.ReactNode
}

export function IntegrationCard({
  provider,
  title,
  description,
  icon,
  connected,
  lastSyncedAt,
  onConnect,
  onDisconnect,
  onSync,
  syncing,
  children,
}: IntegrationCardProps) {
  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-muted">
            {icon}
          </div>
          <div>
            <CardTitle className="text-base">{title}</CardTitle>
            <p className="text-sm text-muted-foreground">{description}</p>
          </div>
        </div>
        <Badge variant={connected ? 'default' : 'outline'}>
          {connected ? (
            <span className="flex items-center gap-1">
              <Check className="h-3 w-3" /> Connected
            </span>
          ) : (
            'Not connected'
          )}
        </Badge>
      </CardHeader>
      <CardContent className="space-y-4">
        {lastSyncedAt && (
          <p className="text-xs text-muted-foreground">
            Last synced: {new Date(lastSyncedAt).toLocaleString()}
          </p>
        )}
        {children}
        <div className="flex gap-2">
          {!connected && onConnect && (
            <Button size="sm" onClick={onConnect}>
              Connect
            </Button>
          )}
          {connected && onSync && (
            <Button variant="outline" size="sm" onClick={onSync} disabled={syncing}>
              <RefreshCw className={`mr-2 h-4 w-4 ${syncing ? 'animate-spin' : ''}`} />
              Sync Now
            </Button>
          )}
          {connected && onDisconnect && (
            <Button variant="outline" size="sm" onClick={onDisconnect}>
              <X className="mr-2 h-4 w-4" />
              Disconnect
            </Button>
          )}
        </div>
      </CardContent>
    </Card>
  )
}
