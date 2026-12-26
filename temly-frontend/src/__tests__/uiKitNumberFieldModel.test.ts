import { describe, expect, it } from 'vitest'
import { clampUiKitNumber, isUiKitNumberPasteAllowed } from '@/common/components/uiKitNumberFieldModel'

describe('UI-kit number field model', () => {
  it('clamps values to the configured bounds and step', () => {
    expect(clampUiKitNumber(9.7, 0, 10, 0.25)).toBe(9.75)
    expect(clampUiKitNumber(12, 0, 10, 1)).toBe(10)
    expect(clampUiKitNumber(-2, 0, 10, 1)).toBe(0)
  })

  it('accepts only the number format configured for the field', () => {
    expect(isUiKitNumberPasteAllowed('3,5', true, false)).toBe(true)
    expect(isUiKitNumberPasteAllowed('3,5', false, false)).toBe(false)
    expect(isUiKitNumberPasteAllowed('1e3', true, false)).toBe(false)
    expect(isUiKitNumberPasteAllowed('4x', true, false)).toBe(false)
    expect(isUiKitNumberPasteAllowed('-4', false, true)).toBe(true)
  })
})
