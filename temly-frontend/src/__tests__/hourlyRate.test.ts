import { describe, expect, it } from 'vitest'
import { HOURLY_RATE_MAX, isHourlyRateValid } from '@/modules/workspace/hourlyRate'

describe('hourly rate validation', () => {
  it('allows an unset value and valid decimal rates up to the shared maximum', () => {
    expect(isHourlyRateValid('')).toBe(true)
    expect(isHourlyRateValid('100.25')).toBe(true)
    expect(isHourlyRateValid('1500,50')).toBe(true)
    expect(isHourlyRateValid('999998,99')).toBe(true)
    expect(isHourlyRateValid('999999,00')).toBe(true)
    expect(isHourlyRateValid(String(HOURLY_RATE_MAX))).toBe(true)
  })

  it('rejects values over the maximum, excess precision, and exponent notation', () => {
    expect(isHourlyRateValid('999999.01')).toBe(false)
    expect(isHourlyRateValid('1000000')).toBe(false)
    expect(isHourlyRateValid('10000000')).toBe(false)
    expect(isHourlyRateValid('1.234')).toBe(false)
    expect(isHourlyRateValid('1e6')).toBe(false)
    expect(isHourlyRateValid('-1')).toBe(false)
    expect(isHourlyRateValid('1a')).toBe(false)
  })
})
