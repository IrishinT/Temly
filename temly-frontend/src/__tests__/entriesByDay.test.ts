import { describe, it, expect } from 'vitest'
import dayjs from 'dayjs'
import isoWeek from 'dayjs/plugin/isoWeek'
import type { TimeEntryResponse } from '@/modules/tracker/types'
import { groupEntriesByDay } from '@/modules/analytics/utils/entriesByDay'

// isoWeekday в groupEntriesByDay требует плагин, который в приложении подключает другой модуль
dayjs.extend(isoWeek)

function entry(id: number, startTime: string, overrides: Partial<TimeEntryResponse> = {}): TimeEntryResponse {
  return {
    id,
    startTime,
    endTime: startTime,
    duration: 60,
    durationSeconds: 60,
    description: 'Задача',
    projectId: 1,
    userId: 1,
    tags: [],
    ...overrides
  } as TimeEntryResponse
}

describe('groupEntriesByDay', () => {
  it('не объединяет одинаковые задачи разных участников в одну группу', () => {
    const days = groupEntriesByDay([
      entry(1, '2026-11-15T12:00:00Z', { userId: 1 }),
      entry(2, '2026-11-15T13:00:00Z', { userId: 2 })
    ])

    expect(days).toHaveLength(1)
    expect(days[0].groups).toHaveLength(2)
    expect(days[0].totalDurationSeconds).toBe(120)
  })

  it('раскладывает записи по дням от новых к старым', () => {
    const days = groupEntriesByDay([
      entry(1, '2026-11-14T12:00:00Z'),
      entry(2, '2026-11-15T12:00:00Z')
    ])

    expect(days.map(d => d.date)).toEqual(['2026-11-15', '2026-11-14'])
  })
})
