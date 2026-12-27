import { describe, it, expect } from 'vitest'
import {
  buildIsoFromParts,
  calcDurationSeconds,
  clampDigits,
  isValidTimeParts,
  isoToTimeParts,
  resolveEndIso
} from '@/modules/tracker/utils/timeInput'

describe('isValidTimeParts', () => {
  it('принимает границы суток', () => {
    expect(isValidTimeParts('00', '00')).toBe(true)
    expect(isValidTimeParts('23', '59')).toBe(true)
  })

  it('отклоняет часы и минуты вне диапазона и неполный ввод', () => {
    expect(isValidTimeParts('24', '00')).toBe(false)
    expect(isValidTimeParts('12', '60')).toBe(false)
    expect(isValidTimeParts('1', '30')).toBe(false)
  })
})

describe('clampDigits', () => {
  it('оставляет только цифры и обрезает до длины', () => {
    expect(clampDigits('1a2b3', 2)).toBe('12')
  })
})

describe('isoToTimeParts and buildIsoFromParts', () => {
  it('переводит ISO в части времени и обратно, сохраняя дату', () => {
    expect(isoToTimeParts('2026-11-15T09:05:00Z')).toEqual({ h: '09', m: '05' })
    expect(buildIsoFromParts('2026-11-15T10:00:00Z', '14', '30')).toBe('2026-11-15T14:30:00.000Z')
  })

  it('возвращает пустые части для пустого значения', () => {
    expect(isoToTimeParts(null)).toEqual({ h: '', m: '' })
  })
})

describe('resolveEndIso', () => {
  it('сохраняет переход на следующие сутки при совпадении начала и конца', () => {
    const start = buildIsoFromParts('2026-11-15T10:00:00Z', '09', '30')
    const end = resolveEndIso(start, '09', '30')
    expect(calcDurationSeconds(start, end)).toBe(86400)
  })

  it('сохраняет дату начала, если конец позже начала', () => {
    expect(resolveEndIso('2026-11-15T09:00:00Z', '11', '00')).toBe('2026-11-15T11:00:00.000Z')
  })

  it('переносит конец на следующий день, если он раньше начала (переход через полночь)', () => {
    expect(resolveEndIso('2026-11-15T22:00:00Z', '01', '00')).toBe('2026-11-16T01:00:00.000Z')
  })
})

describe('calcDurationSeconds', () => {
  it('считает длительность в секундах', () => {
    expect(calcDurationSeconds('2026-11-15T09:00:00Z', '2026-11-15T10:30:00Z')).toBe(5400)
  })

  it('возвращает 0, если конец раньше начала', () => {
    expect(calcDurationSeconds('2026-11-15T10:30:00Z', '2026-11-15T09:00:00Z')).toBe(0)
  })
})
