'use client'

import { Badge } from '@/components/ui/badge'
import { X } from 'lucide-react'
import { cn } from '@/lib/utils/cn'

interface SkillBadgeProps {
  skillName: string
  proficiency: string
  onRemove?: () => void
}

const proficiencyStyles: Record<string, string> = {
  BEGINNER: 'bg-muted text-muted-foreground',
  INTERMEDIATE: 'bg-blue-100 text-blue-700',
  ADVANCED: 'bg-indigo-100 text-indigo-700',
  EXPERT: 'bg-purple-100 text-purple-700',
}

export function SkillBadge({
  skillName,
  proficiency,
  onRemove,
}: SkillBadgeProps) {
  return (
    <Badge
      variant="secondary"
      className={cn('gap-1', proficiencyStyles[proficiency] ?? '')}
    >
      {skillName}
      <span className="text-xs opacity-70">{proficiency}</span>
      {onRemove && (
        <button
          type="button"
          onClick={onRemove}
          className="ml-1 rounded-full hover:bg-foreground/20"
          aria-label={`Remove ${skillName}`}
        >
          <X className="h-3 w-3" />
        </button>
      )}
    </Badge>
  )
}
