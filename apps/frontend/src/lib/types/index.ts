// ─── API Response Envelope ───────────────────────────────

export interface ApiResponse<T> {
  success: boolean
  data: T
  timestamp: string
}

export interface PaginatedResponse<T> {
  success: boolean
  data: T[]
  pagination: Pagination
  timestamp: string
}

export interface Pagination {
  page: number
  size: number
  totalElements: number
  totalPages: number
  hasNext: boolean
  hasPrevious: boolean
}

export interface ErrorResponse {
  type: string
  title: string
  status: number
  detail: string
  instance: string
  timestamp: string
  correlationId?: string
  errors?: ValidationError[]
}

export interface ValidationError {
  field: string
  message: string
}

// ─── Enums ───────────────────────────────────────────────

export enum AccountStatus {
  PENDING_VERIFICATION = 'PENDING_VERIFICATION',
  ACTIVE = 'ACTIVE',
  SUSPENDED = 'SUSPENDED',
  DEACTIVATED = 'DEACTIVATED',
}

export enum RoleName {
  DEVELOPER = 'DEVELOPER',
  MANAGER = 'MANAGER',
  ADMIN = 'ADMIN',
}

export enum ProficiencyLevel {
  BEGINNER = 'BEGINNER',
  INTERMEDIATE = 'INTERMEDIATE',
  ADVANCED = 'ADVANCED',
  EXPERT = 'EXPERT',
}

export enum TaskStatus {
  OPEN = 'OPEN',
  RECOMMENDATIONS_GENERATED = 'RECOMMENDATIONS_GENERATED',
  ASSIGNED = 'ASSIGNED',
  IN_PROGRESS = 'IN_PROGRESS',
  COMPLETED = 'COMPLETED',
  CANCELLED = 'CANCELLED',
}

export enum TaskComplexity {
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH',
}

export enum AssignmentStatus {
  PENDING = 'PENDING',
  ACCEPTED = 'ACCEPTED',
  DECLINED = 'DECLINED',
  IN_PROGRESS = 'IN_PROGRESS',
  COMPLETED = 'COMPLETED',
  CANCELLED = 'CANCELLED',
}

export enum ConfidenceLevel {
  HIGH = 'HIGH',
  MEDIUM = 'MEDIUM',
  LOW = 'LOW',
}

export enum RecommendationStatus {
  PENDING = 'PENDING',
  GENERATED = 'GENERATED',
  SHORTLISTED = 'SHORTLISTED',
  ACCEPTED = 'ACCEPTED',
  REJECTED = 'REJECTED',
  OVERRIDDEN = 'OVERRIDDEN',
  EXPIRED = 'EXPIRED',
  PROCESSING = 'PROCESSING',
  FAILED = 'FAILED',
}

export enum Availability {
  AVAILABLE = 'AVAILABLE',
  LOW = 'LOW',
  UNAVAILABLE = 'UNAVAILABLE',
}

export enum FeedbackType {
  ACCEPTED = 'ACCEPTED',
  REJECTED = 'REJECTED',
  OVERRIDDEN = 'OVERRIDDEN',
}

// ─── Domain Models ───────────────────────────────────────

export interface User {
  id: string
  email: string
  firstName: string
  lastName: string
  roles: RoleName[]
  status: AccountStatus
}

export interface AuthTokens {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  user: User
}

export interface RegisterResult {
  id: string
  email: string
  status: AccountStatus
  message: string
}

export interface Skill {
  id: string
  skillId: string
  skillName: string
  category: string | null
  proficiency: ProficiencyLevel
  yearsExperience: number | null
  lastUsedAt: string | null
}

export interface SkillTaxonomy {
  id: string
  name: string
  category: string
}

export interface Interest {
  id: string
  name: string
}

export interface Interest {
  id: string
  name: string
}

export interface Project {
  id: string
  name: string
  description: string | null
  role: string | null
  startDate: string | null
  endDate: string | null
  outcome: string | null
  technologies: string[]
}

export interface CareerGoal {
  id: string
  targetRole: string | null
  desiredSkills: string[] | null
  growthAreas: string[] | null
  notes: string | null
}

export interface AvailabilityWindow {
  id: string
  startDate: string
  endDate: string
  reason: string | null
}

export interface Profile {
  userId: string
  firstName: string
  lastName: string
  title: string | null
  bio: string | null
  location: string | null
  timezone: string | null
  avatarUrl: string | null
  linkedinUrl: string | null
  githubUsername: string | null
  completenessPct: number
  skills: Skill[]
  interests: string[]
  projects: Project[]
  careerGoal: CareerGoal | null
  bandwidth: BandwidthInfo | null
  availabilityWindows: AvailabilityWindow[]
}

export interface BandwidthInfo {
  id: string
  currentPct: number
  autoCalculated: boolean
  manuallyOverridden: boolean
}

export interface TaskRequirement {
  id: string
  skillId: string
  skillName: string
  minProficiency: ProficiencyLevel
  weight: number
}

export interface Task {
  id: string
  title: string
  description: string
  domain: string
  complexity: TaskComplexity
  status: TaskStatus
  createdBy: string
  startDate: string | null
  deadline: string | null
  estimatedDurationDays: number | null
  assignedTo: string | null
  requirements: TaskRequirement[]
  recommendationStatus: RecommendationStatus
  externalRef: string | null
  externalSource: string | null
  createdAt: string
}

export interface DimensionScores {
  skillMatch: number
  experienceRelevance: number
  interestAlignment: number
  bandwidthAvailability: number
  careerGoalAlignment: number
  historicalPerformance: number
}

export interface Recommendation {
  id: string
  rank: number
  developerId: string
  developerName: string
  developerTitle: string
  compositeScore: number
  confidence: string
  dimensionScores: DimensionScores
  explanation: string
  potentialConcerns: string | null
  status: string
  shortlisted: boolean
  generatedAt: string
}

export interface RecommendationFeedback {
  feedbackType: FeedbackType
  reason: string | null
  overrideDeveloperId: string | null
}

export interface Assignment {
  id: string
  taskId: string
  taskTitle: string
  developerId: string
  developerName: string
  managerId: string
  managerName: string
  status: AssignmentStatus
  allocationPct: number
  message: string | null
  declineReason: string | null
  outcomeSummary: string | null
  performanceRating: number | null
  assignedAt: string
  acceptedAt: string | null
  completedAt: string | null
}

export type NotificationType =
  | 'ASSIGNMENT_REQUEST'
  | 'ASSIGNMENT_STATUS'
  | 'RECOMMENDATION_READY'
  | 'TASK_UPDATE'
  | 'SYSTEM'

export interface Notification {
  id: string
  type: NotificationType
  title: string
  message: string
  read: boolean
  createdAt: string
}
