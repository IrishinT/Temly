import { describe, it, expect } from 'vitest'
import dayjs from 'dayjs'
import {
  buildIsoFromParts,
  calcDurationSeconds,
  clampDigits,
  isValidTimeParts,
  isoToTimeParts,
  resolveEndIso,
  resolveManualRange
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

describe('resolveManualRange', () => {
  it('в полночь относит начало в 22:00 к предыдущему дню', () => {
    const now = dayjs('2027-01-01T00:00:00Z')
    expect(resolveManualRange('2027-01-01T22:00:00Z', '2027-01-02T00:00:00Z', now)).toEqual({
      startTime: '2026-12-31T22:00:00.000Z',
      endTime: '2027-01-01T00:00:00.000Z'
    })
  })

  it('при повторном вводе выбирает ближайший завершившийся интервал', () => {
    const start = '2026-12-31T09:00:00Z'
    const end = '2026-12-31T10:00:00Z'
    expect(resolveManualRange(start, end, dayjs('2027-01-01T09:59:00Z')).startTime)
      .toBe('2026-12-31T09:00:00.000Z')
    expect(resolveManualRange(start, end, dayjs('2027-01-01T10:00:00Z')).startTime)
      .toBe('2027-01-01T09:00:00.000Z')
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
