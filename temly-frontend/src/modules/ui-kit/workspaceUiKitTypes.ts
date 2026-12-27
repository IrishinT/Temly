import type { WorkspaceSwitcherOption } from '@/modules/workspace/types'
export type { WorkspaceSwitcherOption }

export type WorkspaceLimitItem = {
  label: string
  item: { used: number; limit: number }
}

export type JournalGroup = 'timeEntries' | 'projects' | 'clients' | 'members' | 'settings'

export type JournalDemoEvent = {
  id: number
  eventType: string
  group: JournalGroup
  icon: string
  subject?: string
  actor: string
  actorId: number
  date: string
  details: { icon: string; label: string; text: string }[]
  changes?: { field: string; from: string; to: string }[]
}
