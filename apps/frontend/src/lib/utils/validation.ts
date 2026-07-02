import { z } from 'zod'

export const emailSchema = z.string().email('Invalid email address')

export const passwordSchema = z.string().min(8, 'Password must be at least 8 characters')

export const passwordMatchSchema = z
  .object({
    password: passwordSchema,
    confirmPassword: z.string(),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  })
