export interface DashboardSummaryDto {
  totalSeconds: number
  totalEntriesCount: number
  averageSecondsPerActiveDay: number
  activeMembersCount: number
  totalMembersCount: number
}

export interface ProjectBreakdownDto {
  projectId: number | null
  projectName: string | null
  seconds: number
}

export interface TimelinePointDto {
  date: string
  totalSeconds: number
  projectBreakdown: ProjectBreakdownDto[]
}

export interface CumulativePointDto {
  date: string
  cumulativeSeconds: number
}

export interface ProjectTrendPointDto {
  date: string
  seconds: number
}

export interface ProjectTrendDto {
  projectId: number | null
  projectName: string | null
  points: ProjectTrendPointDto[]
}

export interface ProjectShareDto {
  projectId: number | null
  projectName: string | null
  totalSeconds: number
  percentage: number
}

export interface HeatmapCellDto {
  dayOfWeek: number // 1 (Пн) - 7 (Вс)
  hour: number // 0 - 23
  seconds: number
}

export interface WorkSchedulePointDto {
  date: string
  earliestStart: string
  latestEnd: string
  totalSeconds: number
}

export interface TopTimeEaterDto {
  timeEntryId: number
  description: string | null
  projectId: number | null
  projectName: string | null
  userId: number
  userEmail: string
  durationSeconds: number
}

export interface TeamWorkloadDto {
  userId: number
  userEmail: string
  totalSeconds: number
  percentage: number
}

export interface DashboardResponse {
  summary: DashboardSummaryDto
  timeline: TimelinePointDto[]
  cumulative: CumulativePointDto[]
  projectTrends: ProjectTrendDto[]
  projectShares: ProjectShareDto[]
  heatmap: HeatmapCellDto[]
  workSchedule: WorkSchedulePointDto[]
  topTimeEaters: TopTimeEaterDto[]
  teamWorkload: TeamWorkloadDto[]
}

export interface DashboardFilterState {
  from: string
  to: string
  tz?: string
  projectIds: number[]
  userIds: number[]
}