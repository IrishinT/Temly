// Ограничения, которые пользователь видит в работе. -1 означает «без ограничения»
export interface UserLimitsResponse {
  maxTagsPerEntry: number
  maxBackdateDays: number
  maxBatchSize: number
  maxReportRangeDays: number
}
