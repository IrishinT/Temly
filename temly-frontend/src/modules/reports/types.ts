import type { TimeEntryResponse } from '@/modules/tracker/types'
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

export interface ReportTreeNodeDto {
  dimension: ReportDimension
  id: number | null
  label: string | null
  totalDurationSeconds: number
  percentage: number
  entriesCount: number
  children: ReportTreeNodeDto[]
  entries: TimeEntryResponse[] | null
}

export interface ReportSummaryResponse {
  grandTotalSeconds: number
  totalEntriesCount: number
  tableData: ReportTreeNodeDto[]
  clientShares: ClientShareDto[]
  userShares: UserShareDto[]
  projectTimeline: TimelineDayDto[]
  userTimeline: UserTimelineDayDto[]
}