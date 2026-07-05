'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import useSWR from 'swr'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { IntegrationCard } from '@/components/integration/IntegrationCard'
import { integrationApi } from '@/lib/api/integration'
import { ArrowLeft, GitBranch, MessageSquare, Code } from 'lucide-react'

const GOOGLE_OAUTH_URL = 'http://localhost:8081/oauth2/authorization/google'

export default function IntegrationsPage() {
  const router = useRouter()
  const { data, mutate } = useSWR('/integrations', () => integrationApi.list())
  const [syncing, setSyncing] = useState<string | null>(null)
  const [jiraUrl, setJiraUrl] = useState('')
  const [jiraEmail, setJiraEmail] = useState('')
  const [jiraToken, setJiraToken] = useState('')
  const [jiraKey, setJiraKey] = useState('')
  const [slackUrl, setSlackUrl] = useState('')

  const integrations = data?.data ?? []
  const github = integrations.find((i) => i.provider === 'GITHUB')
  const jira = integrations.find((i) => i.provider === 'JIRA')
  const slack = integrations.find((i) => i.provider === 'SLACK')

  const handleGithubConnect = () => {
    window.location.href = `https://github.com/login/oauth/authorize?client_id=${process.env.NEXT_PUBLIC_GITHUB_CLIENT_ID ?? ''}&scope=read:user,repo`
  }

  const handleGithubSync = async () => {
    setSyncing('github')
    try {
      const res = await integrationApi.syncGithub()
      const imported = res.data?.importedSkills ?? []
      if (imported.length > 0) {
        toast.success(`Synced ${res.data?.reposSynced ?? 0} repos. Imported ${imported.length} skills: ${imported.join(', ')}`)
      } else {
        toast.success(`Synced ${res.data?.reposSynced ?? 0} repos. No new skills to import.`)
      }
      mutate()
    } catch {
      toast.error('Failed to sync GitHub')
    } finally {
      setSyncing(null)
    }
  }
  }

  const handleGithubDisconnect = async () => {
    try {
      await integrationApi.disconnectGithub()
      toast.success('GitHub disconnected')
      mutate()
    } catch {
      toast.error('Failed to disconnect')
    }
  }

  const handleJiraConnect = async () => {
    if (!jiraUrl || !jiraEmail || !jiraToken || !jiraKey) {
      toast.error('Please fill all fields')
      return
    }
    try {
      console.log('Connecting Jira:', { jiraUrl, jiraEmail, jiraKey })
      const res = await integrationApi.connectJira(jiraUrl, jiraEmail, jiraToken, jiraKey)
      console.log('Connect response:', res)
      toast.success('Jira connected')
      mutate()
    } catch (error: any) {
      console.error('Jira connect error:', error)
      const msg = error?.body?.detail || error?.message || 'Failed to connect Jira'
      toast.error(msg)
    }
  }

  const handleJiraSync = async () => {
    setSyncing('jira')
    try {
      const res = await integrationApi.syncJira()
      toast.success(`Imported ${res.data?.issuesImported ?? 0} issues, created ${res.data?.tasksCreated ?? 0} tasks`)
      mutate()
    } catch {
      toast.error('Failed to sync Jira')
    } finally {
      setSyncing(null)
    }
  }

  const handleSlackConnect = async () => {
    if (!slackUrl) {
      toast.error('Please enter webhook URL')
      return
    }
    try {
      await integrationApi.connectSlack(slackUrl)
      toast.success('Slack connected')
      mutate()
    } catch {
      toast.error('Failed to connect Slack')
    }
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="flex items-center gap-4">
        <Button variant="ghost" size="icon" onClick={() => router.push('/dashboard')}>
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <h1 className="text-2xl font-bold">Integrations</h1>
      </div>

      <IntegrationCard
        provider="github"
        title="GitHub"
        description="Sync repos, auto-import skills, and create issues from tasks"
        icon={<Code className="h-6 w-6" />}
        connected={github?.connected ?? false}
        lastSyncedAt={github?.lastSyncedAt ?? null}
        onConnect={handleGithubConnect}
        onSync={handleGithubSync}
        onDisconnect={handleGithubDisconnect}
        syncing={syncing === 'github'}
      />

      {jira?.connected ? (
        <IntegrationCard
          provider="jira"
          title="Jira"
          description="Sync tasks from Jira projects"
          icon={<GitBranch className="h-6 w-6" />}
          connected
          lastSyncedAt={jira.lastSyncedAt ?? null}
          onSync={handleJiraSync}
          onDisconnect={async () => { await integrationApi.disconnectJira(); mutate(); toast.success('Jira disconnected') }}
          syncing={syncing === 'jira'}
        />
      ) : (
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <GitBranch className="h-5 w-5" />
              Jira
            </CardTitle>
            <p className="text-sm text-muted-foreground">Sync tasks from Jira projects</p>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="space-y-2">
              <Label htmlFor="jiraUrl">Jira Server URL</Label>
              <Input id="jiraUrl" placeholder="https://yourname.atlassian.net" value={jiraUrl} onChange={(e) => setJiraUrl(e.target.value)} />
            </div>
            <div className="space-y-2">
              <Label htmlFor="jiraEmail">Email</Label>
              <Input id="jiraEmail" type="email" placeholder="you@example.com" value={jiraEmail} onChange={(e) => setJiraEmail(e.target.value)} />
            </div>
            <div className="space-y-2">
              <Label htmlFor="jiraToken">API Token</Label>
              <Input id="jiraToken" type="password" placeholder="ATATT3xF..." value={jiraToken} onChange={(e) => setJiraToken(e.target.value)} />
            </div>
            <div className="space-y-2">
              <Label htmlFor="jiraKey">Project Key</Label>
              <Input id="jiraKey" placeholder="PROJ" value={jiraKey} onChange={(e) => setJiraKey(e.target.value)} />
            </div>
            <Button size="sm" onClick={handleJiraConnect}>Connect Jira</Button>
          </CardContent>
        </Card>
      )}

      {slack?.connected ? (
        <IntegrationCard
          provider="slack"
          title="Slack"
          description="Get assignment alerts and notifications in Slack"
          icon={<MessageSquare className="h-6 w-6" />}
          connected
          lastSyncedAt={null}
          onDisconnect={async () => { await integrationApi.disconnectSlack(); mutate(); toast.success('Slack disconnected') }}
        />
      ) : (
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <MessageSquare className="h-5 w-5" />
              Slack
            </CardTitle>
            <p className="text-sm text-muted-foreground">Send notifications to Slack channels</p>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="space-y-2">
              <Label htmlFor="slackUrl">Slack Webhook URL</Label>
              <Input id="slackUrl" placeholder="https://hooks.slack.com/services/..." value={slackUrl} onChange={(e) => setSlackUrl(e.target.value)} />
            </div>
            <Button size="sm" onClick={handleSlackConnect}>Connect Slack</Button>
          </CardContent>
        </Card>
      )}
    </div>
  )
}
