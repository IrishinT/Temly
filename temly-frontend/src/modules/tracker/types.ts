export interface TimeEntryResponse {
  id: number
  description: string | null
  startTime: string
  endTime: string | null
  duration: number | null
  projectId: number | null
  projectName: string | null
}

export interface StartTimerRequest {
  projectId?: number | null
  description?: string
}

export interface UpdateTimeEntryRequest {
  description?: string | null
  projectId?: number | null
  startTime?: string
  endTime?: string | null
}

export interface CreateTimeEntryRequest {
  projectId?: number | null
  description?: string | null
  startTime: string
  endTime: string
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