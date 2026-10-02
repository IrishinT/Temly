import type { PaletteColor } from '@/common/types/colors'

export interface DashboardSummaryDto {
  totalSeconds: number
  averageSecondsPerActiveDay: number
}

export interface ProjectBreakdownDto {
  projectId: number | null
  projectName: string | null
  clientId: number | null
  clientName: string | null
  clientColor: PaletteColor | null
  seconds: number
}

export interface TimelinePointDto {
  date: string
  totalSeconds: number
  projectBreakdown: ProjectBreakdownDto[]
}

export interface ClientShareProjectDto {
  projectId: number | null
  projectName: string | null
  totalSeconds: number
  percentage: number
}

export interface ClientShareDto {
  clientId: number | null
  clientName: string | null
  color: PaletteColor | null
  totalSeconds: number
  percentage: number
  projects: ClientShareProjectDto[]
}

export interface AveragePulseDto {
  hour: number
  averageSeconds: number
}

export interface DashboardResponse {
  summary: DashboardSummaryDto
  clientShares: ClientShareDto[]
  projectTimeline: TimelinePointDto[]
  averagePulse: AveragePulseDto[]
}

export interface DashboardFilterState {
  from: string
  to: string
  tz?: string
}