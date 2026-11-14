import type { ClientShareDto, TimelinePointDto, AveragePulseDto } from './charts'

export interface DashboardSummaryDto {
  totalSeconds: number
  averageSecondsPerActiveDay: number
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
