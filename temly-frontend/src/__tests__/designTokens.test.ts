import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

const tokens = readFileSync(new URL('../common/ui/tokens.css', import.meta.url), 'utf8')

describe('UI-kit approved visual tokens', () => {
  it('keeps the approved field fills, primary gradient, and control geometry', () => {
    expect(tokens).toContain('--field-fill-dark: #20252C;')
    expect(tokens).toContain('--field-fill-light: #2C323A;')
    expect(tokens).toContain('--primary-button-fill: linear-gradient(135deg, #5BB4F1 0%, #397FC3 100%);')
    expect(tokens).toContain('--primary-button-radius: 12px;')
    expect(tokens).toContain('--radius-control: 8px;')
  })
})
