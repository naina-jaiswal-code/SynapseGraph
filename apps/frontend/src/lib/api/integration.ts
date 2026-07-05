import { apiClient } from '@/lib/api/client'

export interface IntegrationResponse {
  id: string
  provider: string
  connected: boolean
  lastSyncedAt: string | null
}

export interface GithubSyncResponse {
  reposSynced: number
  languagesDetected: string[]
  suggestedSkills: string[]
  importedSkills: string[]
}

export interface JiraSyncResponse {
  issuesImported: number
  tasksCreated: number
}

export interface GithubRepo {
  fullName: string
  name: string
  language: string | null
}

export const integrationApi = {
  list: () => apiClient.get<IntegrationResponse[]>('/integrations'),
  connectGithub: (code: string) =>
    apiClient.post<IntegrationResponse>('/integrations/github/connect', { code }),
  disconnectGithub: () => apiClient.delete<void>('/integrations/github'),
  syncGithub: () => apiClient.post<GithubSyncResponse>('/integrations/github/sync', {}),
  getGithubRepos: () => apiClient.get<GithubRepo[]>('/integrations/github/repos'),
  createGithubIssue: (repoFullName: string, title: string, description: string) =>
    apiClient.post<string>('/integrations/github/issues', { repoFullName, title, description }),
  connectJira: (serverUrl: string, email: string, apiToken: string, projectKey: string) =>
    apiClient.post<IntegrationResponse>('/integrations/jira/connect', { serverUrl, email, apiToken, projectKey }),
  disconnectJira: () => apiClient.delete<void>('/integrations/jira'),
  syncJira: () => apiClient.post<JiraSyncResponse>('/integrations/jira/sync', {}),
  connectSlack: (webhookUrl: string) =>
    apiClient.post<IntegrationResponse>('/integrations/slack/connect', { webhookUrl }),
  disconnectSlack: () => apiClient.delete<void>('/integrations/slack'),
}
