import { describe, it, expect } from 'vitest'
import type { TimeEntryResponse } from '@/modules/tracker/types'
import { externalEdit, latestExternalEdit } from '@/modules/tracker/utils/entryEdit'

function entry(overrides: Partial<TimeEntryResponse>): TimeEntryResponse {
  return { id: 1, updatedAt: null, updatedById: null, updatedByName: null, ...overrides } as TimeEntryResponse
}

describe('externalEdit', () => {
  it('не показывает самоправку автора записи', () => {
    const e = entry({ updatedById: 7, updatedByName: 'Иван', updatedAt: '2026-11-22T10:00:00Z' })
    expect(externalEdit(e, 7)).toBeNull()
  })

  it('показывает правку другим человеком', () => {
    const e = entry({ updatedById: 9, updatedByName: 'Ольга', updatedAt: '2026-11-22T10:00:00Z' })
    expect(externalEdit(e, 7)).toEqual({ name: 'Ольга', at: '2026-11-22T10:00:00Z' })
  })

  it('в отчётах показывает правку админа в чужой записи, а самоправку автора скрывает', () => {
    const byAdmin = entry({ userId: 7, updatedById: 1, updatedByName: 'Админ', updatedAt: '2026-11-22T10:00:00Z' })
    const bySelf = entry({ userId: 7, updatedById: 7, updatedByName: 'Иван', updatedAt: '2026-11-22T10:00:00Z' })
    expect(externalEdit(byAdmin, 1)).not.toBeNull()
    expect(externalEdit(bySelf, 1)).toBeNull()
  })
})

describe('latestExternalEdit', () => {
  it('берёт самую свежую правку другого человека и игнорирует самоправки', () => {
    const entries = [
      entry({ id: 1, updatedById: 9, updatedByName: 'Ольга', updatedAt: '2026-11-21T10:00:00Z' }),
      entry({ id: 2, updatedById: 9, updatedByName: 'Ольга', updatedAt: '2026-11-22T10:00:00Z' }),
      entry({ id: 3, updatedById: 7, updatedByName: 'Иван', updatedAt: '2026-11-23T10:00:00Z' })
    ]
    expect(latestExternalEdit(entries, 7)?.at).toBe('2026-11-22T10:00:00Z')
  })
})
