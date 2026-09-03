export type ReportDimension = 'PROJECT' | 'USER' | 'DATE' | 'DESCRIPTION'

export interface ReportFilterState {
  from: string
  to: string
  tz?: string
  projectIds: number[]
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
  projectId: number | null
  projectName: string | null
  userId: number
  userEmail: string
}

export interface ReportNode {
  dimension: ReportDimension
  id: number | null
  label: string
  totalDurationSeconds: number
  percentage: number
  entriesCount: number
  children: ReportNode[],
  entries?: ReportTimeEntryDto[]
}

export interface ReportSummaryResponse {
  grandTotalSeconds: number
  totalEntriesCount: number
  roots: ReportNode[]
}