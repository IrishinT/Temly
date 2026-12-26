import { describe, expect, it } from 'vitest'
import { clampNumber, isNumberPasteAllowed } from '@/common/components/numberFieldModel'

describe('UI-kit number field model', () => {
  it('clamps values to the configured bounds and step', () => {
    expect(clampNumber(9.7, 0, 10, 0.25)).toBe(9.75)
    expect(clampNumber(12, 0, 10, 1)).toBe(10)
    expect(clampNumber(-2, 0, 10, 1)).toBe(0)
  })

  it('accepts only the number format configured for the field', () => {
    expect(isNumberPasteAllowed('3,5', true, false)).toBe(true)
    expect(isNumberPasteAllowed('3,5', false, false)).toBe(false)
    expect(isNumberPasteAllowed('1e3', true, false)).toBe(false)
    expect(isNumberPasteAllowed('4x', true, false)).toBe(false)
    expect(isNumberPasteAllowed('-4', false, true)).toBe(true)
  })
})
