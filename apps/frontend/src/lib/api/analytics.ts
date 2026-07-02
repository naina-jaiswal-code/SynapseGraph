import { apiClient } from '@/lib/api/client'

export interface TeamMemberSummary {
  userId: string
  firstName: string
  lastName: string
  title: string
  bandwidthPct: number
  topSkills: string[]
  completenessPct: number
  availability: string
}

export interface TeamAnalyticsResponse {
  totalMembers: number
  activeTasks: number
  pendingAssignments: number
  completedAssignments: number
  avgCompleteness: number
  avgBandwidth: number
  members: TeamMemberSummary[]
}

export interface SkillDistributionItem {
  skillName: string
  category: string
  developerCount: number
  avgProficiency: string
}

export interface WorkloadItem {
  userId: string
  firstName: string
  lastName: string
  bandwidthPct: number
  activeAssignments: number
  availability: string
}

export interface Pagination {
  page: number
  size: number
  totalElements: number
  totalPages: number
  hasNext: boolean
  hasPrevious: boolean
}

export interface PaginatedResponse<T> {
  data: T[]
  pagination: Pagination
}

export interface RecommendationEffectiveness {
  totalRecommendations: number
  top1AcceptanceRate: number
  top3AcceptanceRate: number
  overrideRate: number
}

export interface OrgAnalytics {
  totalDevelopers: number
  totalManagers: number
  totalAdmins: number
  avgProfileCompleteness: number
  totalTasks: number
  activeTasks: number
  totalAssignments: number
  completedAssignments: number
}

export interface SkillGapItem {
  skillName: string
  requiredCount: number
  availableCount: number
  gap: number
}

export interface DeveloperSelfAnalytics {
  profileCompletenessPct: number
  totalAssignments: number
  activeAssignments: number
  completedAssignments: number
  recommendationMatchRate: number
}

export const analyticsApi = {
  getTeamAnalytics: () =>
    apiClient.get<TeamAnalyticsResponse>('/analytics/team'),
  getTeamMembers: (params?: {
    search?: string
    skill?: string
    availability?: string
    page?: number
    size?: number
  }) => {
    const query = new URLSearchParams()
    if (params?.search) query.set('search', params.search)
    if (params?.skill) query.set('skill', params.skill)
    if (params?.availability) query.set('availability', params.availability)
    query.set('page', String(params?.page ?? 0))
    query.set('size', String(params?.size ?? 20))
    return apiClient.get<PaginatedResponse<TeamMemberSummary>>(
      `/analytics/team/members?${query.toString()}`,
    )
  },
  getSkillDistribution: () =>
    apiClient.get<SkillDistributionItem[]>('/analytics/team/skill-distribution'),
  getWorkload: () => apiClient.get<WorkloadItem[]>('/analytics/team/workload'),
}

export const analyticsFullApi = {
  getRecommendationEffectiveness: () =>
    apiClient.get<RecommendationEffectiveness>(
      '/analytics/team/recommendation-effectiveness',
    ),
  getOrgAnalytics: () => apiClient.get<OrgAnalytics>('/analytics/org'),
  getSkillGaps: () => apiClient.get<SkillGapItem[]>('/analytics/org/skill-gaps'),
  getMyAnalytics: () => apiClient.get<DeveloperSelfAnalytics>('/analytics/me'),
}
