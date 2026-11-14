import type { WorkspaceRole } from '@/modules/workspace/types'

export interface LiveCurrentTimerDto {
  timeEntryId: number
  projectId: number | null
  projectName: string | null
  description: string | null
  startTime: string
}

export interface LiveLastCompletedEntryDto {
  timeEntryId: number
  projectId: number | null
  projectName: string | null
  description: string | null
  durationSeconds: number
  endTime: string
}

export interface LiveMemberDto {
  userId: number
  email: string
  userName: string
  role: WorkspaceRole
  isActive: boolean
  todayTrackedSeconds: number
  currentTimer: LiveCurrentTimerDto | null
  lastCompletedEntry: LiveLastCompletedEntryDto | null
}

export interface HourlyPulsePointDto {
  hour: number // 0 - 23
  totalSeconds: number
  activeUsersCount: number
}

export interface LiveProjectShareDto {
  projectId: number | null
  projectName: string | null
  totalSeconds: number
  percentage: number
}

export interface LiveSummaryDto {
  totalMembersCount: number
  activeMembersCount: number
  totalTrackedTodaySeconds: number
}

export interface TeamActivityResponse {
  summary: LiveSummaryDto
  hourlyPulse: HourlyPulsePointDto[]
  projectShare: LiveProjectShareDto[]
  members: LiveMemberDto[]
}

export interface LiveFilterState {
  clientId: number | null
  projectId: number | null
  searchQuery: string
}
