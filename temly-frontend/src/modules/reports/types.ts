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

export interface ReportNode {
  dimension: ReportDimension
  id: number | null
  label: string
  totalDurationSeconds: number
  percentage: number
  entriesCount: number
  children: ReportNode[]
}

export interface ReportSummaryResponse {
  grandTotalSeconds: number
  totalEntriesCount: number
  roots: ReportNode[]
}