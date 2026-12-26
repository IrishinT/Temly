import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

const tokens = readFileSync(new URL('../modules/ui-kit/uiKitTokens.css', import.meta.url), 'utf8')

describe('UI-kit approved visual tokens', () => {
  it('keeps the approved field fills, primary gradient, and control geometry', () => {
    expect(tokens).toContain('--ui-kit-field-fill-dark: #20252C;')
    expect(tokens).toContain('--ui-kit-field-fill-light: #2C323A;')
    expect(tokens).toContain('--ui-kit-primary-button-fill: linear-gradient(135deg, #5BB4F1 0%, #397FC3 100%);')
    expect(tokens).toContain('--ui-kit-primary-button-radius: 12px;')
    expect(tokens).toContain('--ui-kit-radius-control: 8px;')
  })
})
