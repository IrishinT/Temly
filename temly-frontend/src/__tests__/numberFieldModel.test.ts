import { describe, expect, it } from 'vitest'
import { clampNumber, isNumberInputAllowed } from '@/common/components/numberFieldModel'

describe('UI-kit number field model', () => {
  it('clamps values to the configured bounds and step', () => {
    expect(clampNumber(9.7, 0, 10, 0.25)).toBe(9.75)
    expect(clampNumber(12, 0, 10, 1)).toBe(10)
    expect(clampNumber(-2, 0, 10, 1)).toBe(0)
  })

  it('applies configurable digit, precision, and maximum constraints to the whole value', () => {
    const options = { allowDecimal: true, allowNegative: false, max: 999_999, maxIntegerDigits: 6, precision: 2 }
    for (const value of ['', '0', '100', '1500,50', '999998,99', '999999', '999999.00', '999999,']) {
      expect(isNumberInputAllowed(value, options), value).toBe(true)
    }
    for (const value of ['-1', '1000000', '10000000', '999999.01', '1.234', '1e6', 'abc']) {
      expect(isNumberInputAllowed(value, options), value).toBe(false)
    }
    expect(isNumberInputAllowed('1e6', { allowDecimal: true, allowNegative: false })).toBe(false)
    expect(isNumberInputAllowed('1,5', { allowDecimal: false, allowNegative: false })).toBe(false)
    expect(isNumberInputAllowed(',', { allowDecimal: false, allowNegative: false })).toBe(false)
  })

  it('supports an empty, non-decimal field with a configurable three-digit maximum', () => {
    const options = { allowDecimal: false, allowNegative: false, max: 999, maxIntegerDigits: 3, precision: 0 }
    for (const value of ['', '0', '1', '999']) expect(isNumberInputAllowed(value, options), value).toBe(true)
    for (const value of ['-1', '1000', '1.0', '1,0', '1e3', 'abc']) {
      expect(isNumberInputAllowed(value, options), value).toBe(false)
    }
  })
})
