import type { PaletteColor } from '@/common/types/colors'
import type { TagResponse } from '@/modules/tags/types'

export interface TimeEntryResponse {
  id: number
  description: string | null
  startTime: string
  endTime: string | null
  duration: number | null
  
  projectId: number | null
  projectName: string | null
  
  clientId: number | null
  clientName: string | null
  clientColor: PaletteColor | null
  
  tags: TagResponse[]
  
  // Поля, которые приходят при определенных условиях (например, в сводке за неделю)
  daysOffset?: number
  isRunning?: boolean
}

export interface StartTimerRequest {
  projectId?: number | null
  description?: string | null
  tagIds?: number[]
}

export interface UpdateTimeEntryRequest {
  description?: string | null
  projectId?: number | null
  startTime?: string
  endTime?: string | null
  tagIds?: number[]
}

export interface CreateTimeEntryRequest {
  projectId?: number | null
  description?: string | null
  startTime: string
  endTime: string
  tagIds?: number[]
}

export interface HistoryEntryGroup {
  groupKey: string
  description: string | null
  projectId: number | null
  projectName: string | null
  totalDuration: number
  items: TimeEntryResponse[]
}

export interface HistoryDayGroup {
  dateKey: string
  dayTitle: string
  totalDuration: number
  entryGroups: HistoryEntryGroup[]
}

export interface WeekSummary {
  startDate: string
  endDate: string
  weekLabel: string
  totalDuration: number
  days: HistoryDayGroup[]
}