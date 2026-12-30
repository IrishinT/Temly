import type { PaletteColor } from '@/common/types/colors'
import type { TagStub } from '@/modules/tags/types'

export interface SuggestedTask {
  rawDescription: string
  projectId: number | null
  projectName: string | null
  clientId: number | null
  clientName: string | null
  clientColor: PaletteColor | null
  tagIds: number[]
  tags: TagStub[]
}

export interface TimeEntryResponse {
  id: number
  description: string | null
  startTime: string
  originalStartTime: string
  endTime: string | null
  duration: number | null
  durationSeconds?: number

  projectId: number | null
  projectName: string | null

  // Автор записи: приходят в ответах отчётов (список записей), в трекере могут отсутствовать
  userId?: number
  userName?: string

  // Последняя правка: null, если запись не правили. Бэкенд отдаёт и правку самим владельцем
  updatedAt?: string | null
  updatedById?: number | null
  updatedByName?: string | null

  clientId: number | null
  clientName: string | null
  clientColor: PaletteColor | null

  tags: TagStub[]

  // Поля, которые приходят при определенных условиях (например, в сводке за неделю)
  daysOffset?: number
  isRunning?: boolean

  isProjectArchived?: boolean
  // Источник записи в плоском отчёте; null для записей до появления признака
  isManual?: boolean | null
}

export interface TimeEntryAuditFieldChange {
  oldValue: unknown
  newValue: unknown
}

export interface TimeEntryAuditChanges {
  description?: TimeEntryAuditFieldChange
  projectId?: TimeEntryAuditFieldChange
  startTime?: TimeEntryAuditFieldChange
  endTime?: TimeEntryAuditFieldChange
  duration?: TimeEntryAuditFieldChange
  tagIds?: TimeEntryAuditFieldChange
}

export interface TimeEntryAuditEvent {
  id: number
  timeEntryId: number
  actorUserId: number
  actorName: string
  action: 'CREATED' | 'UPDATED' | 'DELETED' | 'TIMER_STARTED' | 'TIMER_STOPPED'
  changedAt: string
  changes: TimeEntryAuditChanges
}

export interface TimeEntryAuditPage {
  content: TimeEntryAuditEvent[]
  page: { size: number; number: number; totalElements: number; totalPages: number }
}

export interface StartTimerRequest {
  projectId?: number | null
  description?: string | null
  tagIds?: number[]
}

export interface UpdateTimeEntryRequest {
  description?: string | null
  projectId?: number | null
  startTime?: string
  endTime?: string | null
  tagIds?: number[]
}

export interface CreateTimeEntryRequest {
  projectId?: number | null
  description?: string | null
  startTime: string
  endTime: string
  tagIds?: number[]
}

export interface TimerEntryGroupDto {
  groupKey: string
  description: string | null
  projectId: number | null
  projectName: string | null
  clientId: number | null
  clientName: string | null
  clientColor: import('@/common/types/colors').PaletteColor | null
  tags: TagStub[]
  totalDurationSeconds: number
  entries: TimeEntryResponse[]
  isProjectArchived?: boolean
  // Автор группы: задаётся только в отчётах, где группы собираются из записей разных участников
  userId?: number
  userName?: string
}

export interface TimerDayGroupDto {
  date: string          // Дата ISO (например "2026-09-06")
  dayOfWeek: number     // 1 (Пн) - 7 (Вс)
  totalDurationSeconds: number
  groups: TimerEntryGroupDto[]
}

export interface TimerWeekResponse {
  startDate: string     // "2026-08-31"
  endDate: string       // "2026-09-06"
  weekTotalDurationSeconds: number
  days: TimerDayGroupDto[]
}


// ТИПЫ ДЛЯ ПАКЕТНЫХ ОПЕРАЦИЙ (BATCH)

export interface BatchDeleteRequest {
  ids: number[]
}

export interface BatchUpdateRequest {
  ids: number[]
  description?: string | null
  projectId?: number | null
  clearProject?: boolean
  tagIds?: number[] | null // [] - очистить, [1, 2] - заменить, null/undefined - не трогать
}
