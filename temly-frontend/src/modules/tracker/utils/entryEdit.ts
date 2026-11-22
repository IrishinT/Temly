import type { TimeEntryResponse } from '@/modules/tracker/types'

export interface ExternalEdit {
  name: string
  at: string | null
}

/**
 * Последняя правка записи, если её сделал не автор записи. Самоправку автора не показываем.
 * Автор берётся из entry.userId (есть в отчётах, где смотрит админ), а если его нет,
 * это текущий пользователь: в трекере он же автор своих записей.
 */
export function externalEdit(entry: TimeEntryResponse, viewerId: number | undefined): ExternalEdit | null {
  if (!entry.updatedByName) return null
  const authorId = entry.userId ?? viewerId
  if (entry.updatedById != null && entry.updatedById === authorId) return null
  return { name: entry.updatedByName, at: entry.updatedAt ?? null }
}

/** Самая свежая правка среди записей группы, сделанная не автором записи */
export function latestExternalEdit(entries: TimeEntryResponse[], viewerId: number | undefined): ExternalEdit | null {
  const edits = entries
    .map(e => externalEdit(e, viewerId))
    .filter((e): e is ExternalEdit => e !== null)
  edits.sort((a, b) => (b.at ?? '').localeCompare(a.at ?? ''))
  return edits[0] ?? null
}
