import type { PaletteColor } from '@/common/types/colors'
import type { TagResponse } from '@/modules/tags/types'
import type { 
  ClientShareDto, 
  UserShareDto, 
  TimelineDayDto, 
  UserTimelineDayDto 
} from '@/modules/dashboard/types'

export type ReportDimension = 'CLIENT' | 'PROJECT' | 'USER' | 'DATE' | 'DESCRIPTION'

export interface ReportFilterState {
  from: string
  to: string
  tz?: string
  clientIds: number[]
  projectIds: number[]
  tagIds: number[]
  userIds: number[]
  includeWithoutProject: boolean
  searchQuery: string
  groupBy: ReportDimension[]
}

export interface ReportTimeEntryDto {
  id: number
  description: string | null
  startTime: string
  endTime: string | null
  duration: number | null
  durationSeconds?: number
  projectId: number | null
  projectName: string | null
  clientId: number | null
  clientName: string | null
  clientColor: PaletteColor | null
  tags: TagResponse[]
  userId: number
  userEmail: string
}

export interface ReportNode {
  dimension: ReportDimension
  id: number | null
  label: string | null
  totalDurationSeconds: number
  percentage: number
  entriesCount: number
  children: ReportNode[]
  entries?: ReportTimeEntryDto[]
}

export interface ReportSummaryResponse {
  grandTotalSeconds: number
  totalEntriesCount: number
  roots: ReportNode[]
  clientShares: ClientShareDto[]
  userShares: UserShareDto[]
  projectTimeline: TimelineDayDto[]
  userTimeline: UserTimelineDayDto[]
}