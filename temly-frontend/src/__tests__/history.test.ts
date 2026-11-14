import { describe, it, expect } from 'vitest'
import type { TimeEntryResponse } from '@/modules/tracker/types'
import {
  formatDurationClock,
  hasTimeOverlap,
  isValidTimeRange
} from '@/modules/tracker/utils/history'

function entry(id: number, startTime: string, endTime: string | null): TimeEntryResponse {
  return { id, startTime, endTime } as TimeEntryResponse
}

describe('formatDurationClock', () => {
  it('выводит 00:00:00 для пустой или нулевой длительности', () => {
    expect(formatDurationClock(null)).toBe('00:00:00')
    expect(formatDurationClock(0)).toBe('00:00:00')
  })

  it('выводит часы, минуты и секунды, в том числе больше 24 часов', () => {
    expect(formatDurationClock(3725)).toBe('01:02:05')
    expect(formatDurationClock(90061)).toBe('25:01:01')
  })
})

describe('hasTimeOverlap', () => {
  const existing = [entry(1, '2026-11-15T09:00:00Z', '2026-11-15T10:00:00Z')]

  it('находит пересечение с другой записью', () => {
    expect(hasTimeOverlap(2, '2026-11-15T09:30:00Z', '2026-11-15T10:30:00Z', existing)).toBe(true)
  })

  it('не считает касание границами пересечением', () => {
    expect(hasTimeOverlap(2, '2026-11-15T10:00:00Z', '2026-11-15T11:00:00Z', existing)).toBe(false)
  })

  it('не сравнивает запись с самой собой', () => {
    expect(hasTimeOverlap(1, '2026-11-15T09:30:00Z', '2026-11-15T10:30:00Z', existing)).toBe(false)
  })

  it('игнорирует запущенный таймер без конца', () => {
    const running = [entry(1, '2026-11-15T09:00:00Z', null)]
    expect(hasTimeOverlap(2, '2026-11-15T09:30:00Z', '2026-11-15T10:30:00Z', running)).toBe(false)
  })
})

describe('isValidTimeRange', () => {
  it('требует, чтобы конец был строго позже начала', () => {
    expect(isValidTimeRange('2026-11-15T09:00:00Z', '2026-11-15T10:00:00Z')).toBe(true)
    expect(isValidTimeRange('2026-11-15T09:00:00Z', '2026-11-15T09:00:00Z')).toBe(false)
    expect(isValidTimeRange('2026-11-15T10:00:00Z', '2026-11-15T09:00:00Z')).toBe(false)
  })
})
