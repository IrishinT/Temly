// Ограничения, которые пользователь видит в работе. -1 означает «без ограничения»
export interface UserLimitsResponse {
  maxTagsPerEntry: number
  maxBackdateDays: number
  maxBatchSize: number
  maxReportRangeDays: number
}

// Занятость ресурса воркспейса. used = null, если лимит не задан (-1) и количество не считается
export interface UsageItem {
  used: number | null
  limit: number
}

// Занятость ресурсов текущего воркспейса относительно лимитов
export interface WorkspaceUsageResponse {
  clients: UsageItem
  projects: UsageItem
  tags: UsageItem
  members: UsageItem
}
