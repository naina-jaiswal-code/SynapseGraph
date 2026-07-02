# Frontend Design System

## SynapseGraph — AI-Powered Engineering Talent Intelligence Platform

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |

---

## 1. Design Philosophy

SynapseGraph's frontend prioritizes **clarity, efficiency, and trust**. Managers need fast, scannable interfaces to make decisions. Developers need clean, self-service profile management. The AI must feel transparent and explainable, not opaque.

### Design Principles

| Principle | Description |
|-----------|-------------|
| **Clarity over cleverness** | Every screen communicates its purpose in under 3 seconds |
| **Data-first** | Show the data, not decoration; charts and scores are primary content |
| **Progressive disclosure** | Show summary first, detail on demand (expandable rows, modals) |
| **Explainable AI** | Always show why a recommendation was made; never present AI output without context |
| **Responsive by default** | Works from 1280px desktop to 768px tablet (mobile in Phase 2) |
| **Accessible** | WCAG 2.1 AA; keyboard navigable; screen reader compatible |
| **Consistent** | Same patterns for same actions across all pages |

---

## 2. Color System

### 2.1 Color Tokens (Tailwind + CSS variables)

```css
:root {
  /* Base palette - Slate/neutral */
  --background: 0 0% 100%;          /* white */
  --foreground: 222 47% 11%;        /* slate-900 */
  --muted: 210 40% 96%;             /* slate-100 */
  --muted-foreground: 215 16% 47%;  /* slate-500 */
  --border: 214 32% 91%;            /* slate-200 */
  --input: 214 32% 91%;
  --ring: 222 47% 11%;

  /* Primary - Indigo */
  --primary: 222 47% 11%;           /* slate-900 for buttons */
  --primary-foreground: 210 40% 98%;

  /* Accent - for AI elements */
  --accent: 250 84% 54%;            /* indigo-600 */
  --accent-foreground: 0 0% 100%;

  /* Semantic */
  --destructive: 0 84% 60%;        /* red-500 */
  --destructive-foreground: 0 0% 100%;
  --success: 142 71% 45%;           /* green-600 */
  --success-foreground: 0 0% 100%;
  --warning: 38 92% 50%;            /* amber-500 */
  --warning-foreground: 0 0% 100%;

  /* Recommendation scores */
  --score-high: 142 71% 45%;        /* green-600 */
  --score-medium: 38 92% 50%;       /* amber-500 */
  --score-low: 0 84% 60%;           /* red-500 */

  /* Charts */
  --chart-1: 250 84% 54%;           /* indigo-600 */
  --chart-2: 200 80% 50%;           /* sky-500 */
  --chart-3: 142 71% 45%;           /* green-600 */
  --chart-4: 38 92% 50%;            /* amber-500 */
  --chart-5: 280 65% 60%;           /* purple-500 */

  /* Sidebar */
  --sidebar-background: 222 47% 11%;  /* slate-900 */
  --sidebar-foreground: 210 40% 98%;
  --sidebar-accent: 217 33% 17%;      /* slate-800 */
}
```

### 2.2 Dark Mode (Phase 2)

CSS variables swap via `.dark` class on `<html>`. Same token names, adjusted values.

---

## 3. Typography

| Token | Font | Size | Weight | Line Height | Usage |
|-------|------|------|--------|-------------|-------|
| display-xl | Inter | 3rem (48px) | 700 | 1.1 | Landing hero |
| display-lg | Inter | 2.25rem (36px) | 700 | 1.2 | Page titles |
| heading-lg | Inter | 1.5rem (24px) | 600 | 1.3 | Section headers |
| heading-md | Inter | 1.25rem (20px) | 600 | 1.4 | Card titles |
| heading-sm | Inter | 1rem (16px) | 600 | 1.4 | Widget headers |
| body-lg | Inter | 1.125rem (18px) | 400 | 1.6 | AI explanations |
| body-md | Inter | 1rem (16px) | 400 | 1.5 | Body text |
| body-sm | Inter | 0.875rem (14px) | 400 | 1.5 | Secondary text, table cells |
| caption | Inter | 0.75rem (12px) | 400 | 1.4 | Labels, timestamps |
| mono | JetBrains Mono | 0.875rem (14px) | 400 | 1.5 | Code, scores |

```css
/* Tailwind config */
fontFamily: {
  sans: ['Inter', 'system-ui', 'sans-serif'],
  mono: ['JetBrains Mono', 'monospace'],
}
```

---

## 4. Spacing & Layout

### 4.1 Spacing Scale (Tailwind defaults)

| Token | Value | Usage |
|-------|-------|-------|
| `space-1` | 4px | Tight spacing within components |
| `space-2` | 8px | Component internal padding |
| `space-3` | 12px | Form field spacing |
| `space-4` | 16px | Card padding, list item spacing |
| `space-6` | 24px | Section spacing within cards |
| `space-8` | 32px | Between sections on a page |
| `space-12` | 48px | Major page section breaks |

### 4.2 Layout Grid

| Breakpoint | Width | Layout |
|------------|-------|--------|
| `sm` | < 640px | Single column (mobile, future) |
| `md` | 768px | Single column with sidebar (tablet) |
| `lg` | 1024px | Sidebar + content (desktop) |
| `xl` | 1280px | Sidebar + content + rail (wide desktop) |

### 4.3 Page Layout

```
┌──────────────────────────────────────────────────────┐
│ Header (64px height)                                  │
│ ┌──────────┐ ┌────────────────────────────────────┐ │
│ │ Sidebar  │ │ Page Header (title + actions)      │ │
│ │ (240px)  │ ├────────────────────────────────────┤ │
│ │          │ │                                     │ │
│ │          │ │ Main Content Area                   │ │
│ │          │ │ (max-width: 1200px, centered)       │ │
│ │          │ │                                     │ │
│ │          │ │                                     │ │
│ └──────────┘ └────────────────────────────────────┘ │
└──────────────────────────────────────────────────────┘
```

---

## 5. Component Library

### 5.1 shadcn/ui Base Components

| Component | Usage in SynapseGraph |
|-----------|----------------------|
| Button | Primary actions, form submit, navigation |
| Input | Form fields, search |
| Textarea | Bio, descriptions, messages |
| Select | Skill proficiency, task complexity |
| Checkbox | Notification preferences, filters |
| RadioGroup | Role selection, settings |
| Switch | Toggle preferences, enable/disable |
| Dialog/Modal | Confirmations, detail views |
| Sheet | Mobile sidebar (future) |
| Tabs | Profile sections, analytics tabs |
| Card | Profile summary, recommendation cards |
| Badge | Skill tags, status indicators, confidence |
| Avatar | User avatars in lists |
| Table | Task list, assignment list, audit logs |
| Tooltip | Score explanations, icon meanings |
| Popover | Quick actions, filter menus |
| DropdownMenu | Row actions, sort options |
| Progress | Profile completeness, bandwidth bar |
| Skeleton | Loading states |
| Toast (Sonner) | Action feedback, errors |
| Alert | Warnings, info banners |
| Separator | Section dividers |
| ScrollArea | Nested scrollable regions |

### 5.2 Custom Components

#### ScoreBadge

Displays a recommendation dimension score with color coding.

```
┌─────────────────────────────────┐
│  Skill Match          92/100  ● │  ← green dot (high)
└─────────────────────────────────┘

┌─────────────────────────────────┐
│  Bandwidth            45/100  ● │  ← amber dot (medium)
└─────────────────────────────────┘
```

Props: `label: string`, `score: number`, `max?: number = 100`

Color logic:
- score >= 70: green
- score >= 40: amber
- score < 40: red

#### ConfidenceBadge

```
┌──────────┐  ┌──────────┐  ┌──────────┐
│ HIGH     │  │ MEDIUM   │  │ LOW      │
│ (green)  │  │ (amber)  │  │ (red)    │
└──────────┘  └──────────┘  └──────────┘
```

#### RecommendationCard

```
┌──────────────────────────────────────────────────────┐
│  #1  [Avatar] Marcus Johnson              87.5  ●●● │
│                Senior Software Engineer   /100  HIGH│
│                                                      │
│  ┌─────────────┐ ┌──────────────┐ ┌──────────────┐  │
│  │ Skill: 92   │ │ Experience:88│ │ Interest: 85 │  │
│  └─────────────┘ └──────────────┘ └──────────────┘  │
│  ┌─────────────┐ ┌──────────────┐ ┌──────────────┐  │
│  │Bandwidth:80 │ │ Career: 90   │ │ History: 75  │  │
│  └─────────────┘ └──────────────┘ └──────────────┘  │
│                                                      │
│  📝 "Marcus is an excellent match for this task..."  │
│                                                      │
│  ⚠ Potential concerns: Bandwidth at 60% may be       │
│    insufficient for HIGH complexity task.            │
│                                                      │
│  [Shortlist]  [Assign]  [Provide Feedback]          │
└──────────────────────────────────────────────────────┘
```

#### ProfileCompletenessWidget

```
┌────────────────────────────────────────┐
│  Profile Completeness       85%       │
│  ██████████████████████░░░░░          │
│                                        │
│  ✓ Bio            ✓ Skills (5)        │
│  ✓ Interests (3)  ✓ Experience (2)    │
│  ✓ Availability   ⚠ Career Goals      │
│                                        │
│  [Complete your profile]               │
└────────────────────────────────────────┘
```

#### BandwidthBar

```
  ┌──────────────────────────────┐
  │ ████████░░░░░░░░░░░░  40%    │  ← amber (low availability)
  └──────────────────────────────┘
  Available for new work
```

#### TaskStatusBadge

| Status | Color | Badge |
|--------|-------|-------|
| OPEN | blue | `OPEN` |
| RECOMMENDATIONS_GENERATED | indigo | `RECOMMENDATIONS READY` |
| ASSIGNED | purple | `ASSIGNED` |
| IN_PROGRESS | amber | `IN PROGRESS` |
| COMPLETED | green | `COMPLETED` |
| CANCELLED | gray | `CANCELLED` |

#### AssignmentStatusBadge

| Status | Color | Badge |
|--------|-------|-------|
| PENDING | amber | `PENDING` |
| ACCEPTED | green | `ACCEPTED` |
| DECLINED | red | `DECLINED` |
| IN_PROGRESS | blue | `IN PROGRESS` |
| COMPLETED | green | `COMPLETED` |
| CANCELLED | gray | `CANCELLED` |

#### SkillTag

```
┌──────────────────────┐
│ Java         EXPERT  │  ← proficiency shown as label
└──────────────────────┘
```

Variant by proficiency:
- BEGINNER: muted/gray
- INTERMEDIATE: blue
- ADVANCED: indigo
- EXPERT: purple

---

## 6. Page Layouts

### 6.1 Auth Pages (Login, Register)

```
┌──────────────────────────────────────────────────────┐
│                                                       │
│              ┌──────────────────────┐                 │
│              │     [Logo]           │                 │
│              │                      │                 │
│              │  Welcome back        │                 │
│              │                      │                 │
│              │  [Email input]       │                 │
│              │  [Password input]    │                 │
│              │                      │                 │
│              │  [Login button]      │                 │
│              │                      │                 │
│              │  Forgot password?    │                 │
│              │  Register            │                 │
│              └──────────────────────┘                 │
│                                                       │
└──────────────────────────────────────────────────────┘
```

Centered card on muted background. Max-width 400px.

### 6.2 Manager Dashboard

```
┌──┬───────────────────────────────────────────────────┐
│  │ Dashboard                                        │
│  │ ┌─────────────┐ ┌─────────────┐ ┌─────────────┐  │
│  │ │Team Members │ │Active Tasks │ │Pending Asg │  │
│  │ │     12      │ │      8      │ │      3      │  │
│  │ └─────────────┘ └─────────────┘ └─────────────┘  │
│  │                                                   │
│  │ ┌─────────────────────┐ ┌─────────────────────┐  │
│  │ │ Workload Distribution│ │ Skill Distribution │  │
│  │ │    [Bar Chart]       │ │   [Horizontal Bar]  │  │
│  │ │                      │ │                     │  │
│  │ └─────────────────────┘ └─────────────────────┘  │
│  │                                                   │
│  │ Team Members                          [Search]    │
│  │ ┌─────────────────────────────────────────────┐  │
│  │ │ Name    Title     Bandwidth Skills  Status   │  │
│  │ │ Marcus  Sr. Eng   60%      5      Available │  │
│  │ │ Sarah   Backend   100%     4      Available │  │
│  │ │ ...                                            │  │
│  │ └─────────────────────────────────────────────┘  │
└──┴───────────────────────────────────────────────────┘
```

### 6.3 Developer Profile

```
┌──┬───────────────────────────────────────────────────┐
│  │ My Profile                                       │
│  │ ┌───────────────────────────────────────────────┐│
│  │ │ [Avatar]  Marcus Johnson                      ││
│  │ │           Senior Software Engineer            ││
│  │ │           "Backend engineer passionate..."    ││
│  │ │           [Edit Profile]                      ││
│  │ └───────────────────────────────────────────────┘│
│  │                                                   │
│  │ ┌─────────────────┐  ┌────────────────────────┐  │
│  │ │ Profile         │  │ Skills (5)             │  │
│  │ │ Completeness    │  │ ┌──┐ ┌──┐ ┌──┐ ┌──┐  │  │
│  │ │   85%          │  │ │Jv│ │SB│ │DS│ │Py│  │  │
│  │ │ ████████░░     │  │ └──┘ └──┘ └──┘ └──┘  │  │
│  │ └─────────────────┘  │ [+ Add Skill]          │  │
│  │                       └────────────────────────┘  │
│  │ ┌──────────────────────────────────────────────┐ │
│  │ │ Interests (3)     Experience (2)   Goals (1) │ │
│  │ │ Distributed Sys   Service Mesh    Tech Lead │ │
│  │ │ Machine Learning   Auth Rewrite    Learn Rust│ │
│  │ └──────────────────────────────────────────────┘ │
│  │                                                   │
│  │ ┌──────────────────────────────────────────────┐ │
│  │ │ Bandwidth & Availability                      │ │
│  │ │ Current: 60%  [Update]                        │ │
│  │ │ ████████░░░░░░░░░░  Available                 │ │
│  │ │ Upcoming: PTO Aug 10-20                       │ │
│  │ └──────────────────────────────────────────────┘ │
└──┴───────────────────────────────────────────────────┘
```

### 6.4 Recommendations View

```
┌──┬───────────────────────────────────────────────────┐
│  │ Task: Build distributed tracing                   │
│  │ Status: RECOMMENDATIONS READY    [Regenerate]     │
│  │                                                   │
│  │ AI Recommendations (10 candidates)                │
│  │                                                   │
│  │ ┌──────────────────────────────────────────────┐ │
│  │ │ #1 [Avatar] Marcus Johnson        87.5 HIGH  │ │
│  │ │      Senior Software Engineer      /100       │ │
│  │ │      [Score badges: Skill 92, Exp 88, ...]   │ │
│  │ │      📝 "Marcus is an excellent match..."     │ │
│  │ │      [Shortlist] [Assign] [Feedback]          │ │
│  │ └──────────────────────────────────────────────┘ │
│  │ ┌──────────────────────────────────────────────┐ │
│  │ │ #2 [Avatar] Sarah Lee              72.3 MED  │ │
│  │ │      Backend Engineer              /100       │ │
│  │ │      [Score badges...]                       │ │
│  │ │      📝 "Sarah has solid Java skills..."     │ │
│  │ │      ⚠ Bandwidth at 60% may be insufficient  │ │
│  │ │      [Shortlist] [Assign] [Feedback]          │ │
│  │ └──────────────────────────────────────────────┘ │
│  │ ...                                               │
└──┴───────────────────────────────────────────────────┘
```

---

## 7. Iconography

Using [Lucide Icons](https://lucide.dev) (included with shadcn/ui):

| Icon | Usage |
|------|-------|
| `LayoutDashboard` | Dashboard nav |
| `User` | Profile nav |
| `Briefcase` | Tasks nav |
| `Sparkles` | AI recommendations |
| `Bell` | Notifications |
| `BarChart3` | Analytics nav |
| `Settings` | Settings nav |
| `Shield` | Admin nav |
| `Check` | Completed, accepted, verified |
| `X` | Declined, cancelled, close |
| `Clock` | Pending, in progress |
| `AlertTriangle` | Warnings, potential concerns |
| `Info` | Info, tooltips |
| `TrendingUp` | Score trends, analytics |
| `Star` | Ratings, shortlist |
| `Plus` | Add buttons |
| `Search` | Search inputs |

---

## 8. Animation & Transitions

| Element | Animation | Duration | Easing |
|---------|-----------|----------|--------|
| Page transitions | Fade in | 150ms | ease-out |
| Modal open | Scale + fade | 200ms | ease-out |
| Modal close | Scale + fade | 150ms | ease-in |
| Toast enter | Slide up + fade | 200ms | ease-out |
| Toast exit | Slide right + fade | 150ms | ease-in |
| Skeleton shimmer | Shimmer | 1.5s | linear (infinite) |
| Chart render | Grow from 0 | 400ms | ease-out |
| Score bar fill | Grow from 0 | 600ms | ease-out |
| List item hover | Background change | 100ms | ease |

```css
/* Tailwind config */
transitionTimingFunction: {
  'ease-out': 'cubic-bezier(0.16, 1, 0.3, 1)',
}
```

---

## 9. Responsive Breakpoints

| Breakpoint | Width | Target |
|------------|-------|--------|
| `sm` | 640px | Large phones (future) |
| `md` | 768px | Tablets |
| `lg` | 1024px | Small laptops |
| `xl` | 1280px | Desktops (primary target) |
| `2xl` | 1536px | Wide monitors |

MVP supports `md` and above. Mobile (`sm`) is Phase 2.

---

## 10. Loading & Empty States

### 10.1 Loading States

- **Skeleton**: Gray shimmer placeholders matching content layout
- **Spinner**: Only for button actions (small inline spinner)
- **Progress bar**: For AI recommendation generation (indeterminate until job completes)

### 10.2 Empty States

```
┌──────────────────────────────────────┐
│                                      │
│           [Illustration]             │
│                                      │
│      No recommendations yet          │
│                                      │
│  Recommendations will appear here    │
│  once the AI analyzes the task.      │
│                                      │
│      [Create a Task]                 │
│                                      │
└──────────────────────────────────────┘
```

### 10.3 Error States

```
┌──────────────────────────────────────┐
│                                      │
│         ⚠ Alert Triangle             │
│                                      │
│      Something went wrong            │
│                                      │
│  We couldn't load your tasks.        │
│  Please try again.                   │
│                                      │
│      [Try Again]                     │
│                                      │
└──────────────────────────────────────┘
```

---

## 11. Accessibility Checklist

- [ ] All interactive elements reachable via keyboard (Tab order logical)
- [ ] Focus visible on all interactive elements (focus ring)
- [ ] Color contrast ratio >= 4.5:1 for normal text, >= 3:1 for large text
- [ ] ARIA labels on icon-only buttons
- [ ] Form fields have associated `<label>` elements
- [ ] Error messages linked to fields via `aria-describedby`
- [ ] Tables have `<caption>` or `aria-label`
- [ ] Charts have text alternatives or `aria-label`
- [ ] Modals trap focus and restore on close
- [ ] Dynamic content changes announced via `aria-live`
- [ ] Skip-to-content link present

---

## 12. Testing Strategy

| Test Type | Tool | Coverage |
|-----------|------|----------|
| Unit tests | Jest + React Testing Library | Component rendering, props, callbacks |
| Integration tests | Jest + React Testing Library | Component compositions, form flows |
| E2E tests | Playwright (Phase 2) | Critical user journeys |
| Visual regression | Chromatic (future) | UI regression detection |
| Accessibility | axe-core (integrated in tests) | WCAG compliance |

---

*This design system document is updated whenever new components are added or design tokens change. Changes must be reflected in the Tailwind config and component library.*
