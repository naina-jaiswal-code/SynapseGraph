import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import DashboardPage from './page'

const mocks = vi.hoisted(() => {
  const teamResponse = {
    success: true,
    data: {
      totalMembers: 12,
      activeTasks: 8,
      pendingAssignments: 3,
      completedAssignments: 20,
      avgCompleteness: 75,
      avgBandwidth: 60,
      members: [
        {
          userId: 'u1',
          firstName: 'Alice',
          lastName: 'Smith',
          title: 'Senior Engineer',
          bandwidthPct: 90,
          topSkills: ['React', 'TypeScript', 'Node.js', 'GraphQL'],
          completenessPct: 85,
          availability: 'AVAILABLE',
        },
        {
          userId: 'u2',
          firstName: 'Bob',
          lastName: 'Jones',
          title: 'Backend Engineer',
          bandwidthPct: 10,
          topSkills: ['Java', 'Spring'],
          completenessPct: 70,
          availability: 'UNAVAILABLE',
        },
      ],
    },
    timestamp: '2024-01-01T00:00:00Z',
  }

  const workloadResponse = {
    success: true,
    data: [
      {
        userId: 'u1',
        firstName: 'Alice',
        lastName: 'Smith',
        bandwidthPct: 90,
        activeAssignments: 1,
        availability: 'AVAILABLE',
      },
      {
        userId: 'u2',
        firstName: 'Bob',
        lastName: 'Jones',
        bandwidthPct: 10,
        activeAssignments: 5,
        availability: 'UNAVAILABLE',
      },
    ],
    timestamp: '2024-01-01T00:00:00Z',
  }

  const skillResponse = {
    success: true,
    data: [
      {
        skillName: 'React',
        category: 'Frontend',
        developerCount: 5,
        avgProficiency: 'ADVANCED',
      },
      {
        skillName: 'Java',
        category: 'Backend',
        developerCount: 3,
        avgProficiency: 'EXPERT',
      },
    ],
    timestamp: '2024-01-01T00:00:00Z',
  }

  return { teamResponse, workloadResponse, skillResponse }
})

vi.mock('@/lib/stores/authStore', () => ({
  useAuthStore: () => ({
    user: {
      id: 'manager-1',
      email: 'manager@test.com',
      firstName: 'Manager',
      lastName: 'User',
      roles: ['MANAGER'],
      status: 'ACTIVE',
    },
    accessToken: 'mock-token',
    refreshToken: 'mock-refresh',
    isAuthenticated: true,
    setAuth: vi.fn(),
    clearAuth: vi.fn(),
    setUser: vi.fn(),
  }),
}))

vi.mock('swr', () => ({
  default: vi.fn((key: string) => {
    if (key === '/analytics/team') {
      return {
        data: mocks.teamResponse,
        error: undefined,
        isLoading: false,
        mutate: vi.fn(),
      }
    }
    if (key === '/analytics/team/workload') {
      return {
        data: mocks.workloadResponse,
        error: undefined,
        isLoading: false,
        mutate: vi.fn(),
      }
    }
    if (key === '/analytics/team/skill-distribution') {
      return {
        data: mocks.skillResponse,
        error: undefined,
        isLoading: false,
        mutate: vi.fn(),
      }
    }
    return { data: undefined, error: undefined, isLoading: true, mutate: vi.fn() }
  }),
}))

describe('DashboardPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders stat cards with correct values', () => {
    render(<DashboardPage />)

    expect(screen.getByText('Team Members')).toBeInTheDocument()
    expect(screen.getByText('12')).toBeInTheDocument()
    expect(screen.getByText('Active Tasks')).toBeInTheDocument()
    expect(screen.getByText('8')).toBeInTheDocument()
    expect(screen.getByText('Pending Assignments')).toBeInTheDocument()
    expect(screen.getByText('3')).toBeInTheDocument()
  })

  it('renders team members in the table', () => {
    render(<DashboardPage />)

    const table = screen.getByRole('table')
    expect(within(table).getByText('Alice Smith')).toBeInTheDocument()
    expect(within(table).getByText('Bob Jones')).toBeInTheDocument()
  })

  it('filters team members by the search input', async () => {
    const user = userEvent.setup()
    render(<DashboardPage />)

    const table = screen.getByRole('table')
    expect(within(table).getByText('Alice Smith')).toBeInTheDocument()
    expect(within(table).getByText('Bob Jones')).toBeInTheDocument()

    await user.type(
      screen.getByPlaceholderText('Search by name or skill...'),
      'Alice',
    )

    expect(within(table).getByText('Alice Smith')).toBeInTheDocument()
    expect(within(table).queryByText('Bob Jones')).not.toBeInTheDocument()
  })
})
