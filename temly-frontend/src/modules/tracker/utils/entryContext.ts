import type { ComputedRef, InjectionKey } from 'vue'
import type { ProjectResponse } from '@/modules/projects/types'
import type { TagResponse } from '@/modules/tags/types'

/**
 * Где показан список записей. Трекер — личный список пользователя, отчёты — записи всех участников.
 * В отчётах запуск чужих записей не предлагаем, а поля чужих записей блокируются по правам.
 */
export interface TimeEntryContext {
  mode: 'tracker' | 'report'
  // Можно ли удалять записи в этом списке (кнопка корзины, с учётом canEditUser в строке)
  canDelete: boolean
  // Можно ли править записи пользователя ownerId. Не задано: все записи редактируемы (трекер)
  canEditUser?: (ownerId?: number) => boolean
}

export const TRACKER_ENTRY_CONTEXT: TimeEntryContext = { mode: 'tracker', canDelete: true }

export const timeEntryContextKey: InjectionKey<ComputedRef<TimeEntryContext>> = Symbol('timeEntryContext')
export const timeEntryOptionsKey: InjectionKey<{ projects: ProjectResponse[]; tags: TagResponse[] }> = Symbol('timeEntryOptions')

/**
 * Право править запись в отчётах: OWNER и ADMIN правят любые записи (TIME_ENTRIES_MANAGE_ALL),
 * остальные — только свои.
 */
export function canEditReportEntry(
  canManageAll: boolean,
  viewerId: number | undefined,
  ownerId: number | undefined
): boolean {
  return canManageAll || (viewerId !== undefined && viewerId === ownerId)
}

/** Запись только для просмотра: поля блокируются, корзины нет */
export function isReadOnlyEntry(context: TimeEntryContext, ownerId?: number): boolean {
  return context.canEditUser ? !context.canEditUser(ownerId) : false
}
