import type { TimeEntryResponse } from '@/modules/tracker/types'
import type { ClientShareDto, UserShareDto, TimelineDayDto, UserTimelineDayDto } from './charts'

export type ReportDimension = 'CLIENT' | 'PROJECT' | 'USER' | 'DATE' | 'DESCRIPTION'

export type ReportColumn = 'DATE' | 'USER' | 'CLIENT' | 'PROJECT' | 'TAGS' | 'DESCRIPTION' | 'START_TIME' | 'END_TIME' | 'DURATION_TIME' | 'DURATION_DEC'
export type ReportDurationFormatter = 'HOURS_MINUTES' | 'HOURS_MINUTES_SECONDS' | 'PADDED_HOURS_MINUTES' | 'PADDED_HOURS_MINUTES_SECONDS'

export interface ReportExportSettings {
  includedColumns: ReportColumn[]
  durationFormatter: ReportDurationFormatter
}

interface ReportExportFilterSelection {
  id: number
  name: string | null
}

export interface ReportExportFilterSnapshot {
  from: string
  to: string
  timeZone: string
  clients: ReportExportFilterSelection[]
  projects: ReportExportFilterSelection[]
  users: ReportExportFilterSelection[]
  tags: ReportExportFilterSelection[]
  includeWithoutProject: boolean
  searchQuery: string | null
}

export interface ReportExportHistoryItem {
  id: number
  fileName: string
  createdByUserId: number | null
  createdByName: string | null
  createdAt: string
  expiresAt: string
  filterSnapshot: ReportExportFilterSnapshot | null
}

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

// Страница Spring Data в режиме VIA_DTO
export interface ReportEntriesPage {
  content: ReportEntryDto[]
  page: { size: number; number: number; totalElements: number; totalPages: number }
}

export interface ReportEntryDto extends TimeEntryResponse {
  isManual: boolean | null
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
