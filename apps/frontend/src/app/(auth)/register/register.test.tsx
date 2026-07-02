import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import RegisterPage from './page'
import { authApi } from '@/lib/api/auth'
import { AccountStatus } from '@/lib/types'

vi.mock('sonner', () => ({
  toast: {
    success: vi.fn(),
    error: vi.fn(),
  },
}))

vi.mock('@/lib/stores/authStore', () => ({
  useAuthStore: (selector: (state: Record<string, unknown>) => unknown) =>
    selector({
      setAuth: vi.fn(),
      clearAuth: vi.fn(),
      setUser: vi.fn(),
      isAuthenticated: false,
      accessToken: null,
      refreshToken: null,
      user: null,
    }),
}))

vi.mock('@/lib/api/auth', () => ({
  authApi: {
    register: vi.fn(),
  },
}))

const mockRegisterResponse = {
  success: true,
  data: {
    id: '1',
    email: 'test@test.com',
    status: AccountStatus.PENDING_VERIFICATION,
    message: 'Account created. Please verify your email.',
  },
  timestamp: new Date().toISOString(),
}

describe('RegisterPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(authApi.register).mockResolvedValue(mockRegisterResponse)
  })

  it('renders all form fields', () => {
    render(<RegisterPage />)
    expect(screen.getByLabelText('First name')).toBeInTheDocument()
    expect(screen.getByLabelText('Last name')).toBeInTheDocument()
    expect(screen.getByLabelText('Email')).toBeInTheDocument()
    expect(screen.getByLabelText('Password')).toBeInTheDocument()
    expect(screen.getByLabelText('Confirm password')).toBeInTheDocument()
  })

  it('shows validation error for short password', async () => {
    const user = userEvent.setup()
    render(<RegisterPage />)

    await user.type(screen.getByLabelText('First name'), 'Test')
    await user.type(screen.getByLabelText('Last name'), 'User')
    await user.type(screen.getByLabelText('Email'), 'test@test.com')
    await user.type(screen.getByLabelText('Password'), 'short')
    await user.type(screen.getByLabelText('Confirm password'), 'short')
    await user.click(screen.getByRole('button', { name: /register/i }))

    expect(
      await screen.findByText('Password must be at least 8 characters')
    ).toBeInTheDocument()
  })

  it('shows validation error for mismatched passwords', async () => {
    const user = userEvent.setup()
    render(<RegisterPage />)

    await user.type(screen.getByLabelText('First name'), 'Test')
    await user.type(screen.getByLabelText('Last name'), 'User')
    await user.type(screen.getByLabelText('Email'), 'test@test.com')
    await user.type(screen.getByLabelText('Password'), 'password123')
    await user.type(screen.getByLabelText('Confirm password'), 'password456')
    await user.click(screen.getByRole('button', { name: /register/i }))

    expect(
      await screen.findByText('Passwords do not match')
    ).toBeInTheDocument()
  })

  it('has link to login page', () => {
    render(<RegisterPage />)
    const loginLink = screen.getByRole('link', { name: /login/i })
    expect(loginLink).toBeInTheDocument()
    expect(loginLink).toHaveAttribute('href', '/login')
  })
})
