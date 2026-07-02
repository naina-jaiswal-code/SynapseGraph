import { apiClient } from '@/lib/api/client'
import type { Profile, Skill, Project, CareerGoal, AvailabilityWindow } from '@/lib/types'

export interface ProfileRequest {
  title?: string
  bio?: string
  location?: string
  timezone?: string
  avatarUrl?: string
  linkedinUrl?: string
  githubUsername?: string
}

export interface DeveloperSkillRequest {
  skillId: string
  proficiency: string
  yearsExperience?: number
  lastUsedAt?: string
}

export interface ProjectRequest {
  name: string
  description?: string
  role?: string
  startDate: string
  endDate?: string
  outcome?: string
  technologyIds?: string[]
}

export interface CareerGoalRequest {
  targetRole?: string
  desiredSkills?: string[]
  growthAreas?: string[]
  notes?: string
}

export interface BandwidthRequest {
  currentPct: number
  autoCalculated: boolean
}

export interface AvailabilityWindowRequest {
  startDate: string
  endDate: string
  reason?: string
}

export interface SkillTaxonomyItem {
  id: string
  name: string
  category: string
}

export interface BandwidthResponse {
  id: string
  currentPct: number
  autoCalculated: boolean
  manuallyOverridden: boolean
}

export const profileApi = {
  getMyProfile: () => apiClient.get<Profile>('/profiles/me'),
  updateMyProfile: (data: ProfileRequest) => apiClient.put<Profile>('/profiles/me', data),
  getCompleteness: () =>
    apiClient.get<{ completenessPct: number }>('/profiles/me/completeness'),

  getMySkills: () => apiClient.get<Skill[]>('/profiles/me/skills'),
  addSkill: (data: DeveloperSkillRequest) =>
    apiClient.post<Skill>('/profiles/me/skills', data),
  updateSkill: (id: string, data: DeveloperSkillRequest) =>
    apiClient.put<Skill>(`/profiles/me/skills/${id}`, data),
  removeSkill: (id: string) =>
    apiClient.delete<void>(`/profiles/me/skills/${id}`),

  getSkillsTaxonomy: () =>
    apiClient.get<SkillTaxonomyItem[]>('/skills'),
  getSkillCategories: () => apiClient.get<string[]>('/skills/categories'),

  getMyInterests: () => apiClient.get<string[]>('/profiles/me/interests'),
  addInterest: (interestId: string) =>
    apiClient.post<void>('/profiles/me/interests', { interestId }),
  removeInterest: (interestId: string) =>
    apiClient.delete<void>(`/profiles/me/interests/${interestId}`),
  getInterestsTaxonomy: () => apiClient.get<string[]>('/interests'),

  getMyProjects: () => apiClient.get<Project[]>('/profiles/me/projects'),
  addProject: (data: ProjectRequest) =>
    apiClient.post<Project>('/profiles/me/projects', data),
  updateProject: (id: string, data: ProjectRequest) =>
    apiClient.put<Project>(`/profiles/me/projects/${id}`, data),
  removeProject: (id: string) =>
    apiClient.delete<void>(`/profiles/me/projects/${id}`),

  getCareerGoals: () =>
    apiClient.get<CareerGoal | null>('/profiles/me/career-goals'),
  updateCareerGoals: (data: CareerGoalRequest) =>
    apiClient.put<CareerGoal>('/profiles/me/career-goals', data),

  getBandwidth: () =>
    apiClient.get<BandwidthResponse | null>('/profiles/me/bandwidth'),
  setBandwidth: (data: BandwidthRequest) =>
    apiClient.put<BandwidthResponse>('/profiles/me/bandwidth', data),
  getAvailabilityWindows: () =>
    apiClient.get<AvailabilityWindow[]>('/profiles/me/availability'),
  addAvailabilityWindow: (data: AvailabilityWindowRequest) =>
    apiClient.post<AvailabilityWindow>('/profiles/me/availability', data),
  removeAvailabilityWindow: (id: string) =>
    apiClient.delete<void>(`/profiles/me/availability/${id}`),
}
