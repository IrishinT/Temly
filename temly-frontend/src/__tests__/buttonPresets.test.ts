import { describe, expect, it } from 'vitest'
import { getBaseButtonPreset } from '@/common/components/buttonPresets'

describe('UI-kit button public presets', () => {
  it('maps regular variants to the approved Vuetify variant and central class', () => {
    expect(getBaseButtonPreset('primary')).toEqual({ vuetifyVariant: 'flat', classes: ['button--primary-filled'] })
    expect(getBaseButtonPreset('secondary')).toEqual({
      vuetifyVariant: 'tonal',
      classes: ['button--secondary', 'button--secondary-neutral']
    })
    expect(getBaseButtonPreset('outlined')).toEqual({ vuetifyVariant: 'outlined', classes: ['button--outlined'] })
    expect(getBaseButtonPreset('ghost')).toEqual({ vuetifyVariant: 'text', classes: ['button--ghost'] })
  })

  it('requires a semantic tone and maps error to the existing danger token', () => {
    expect(() => getBaseButtonPreset('semantic-filled')).toThrow('semantic is required')
    expect(getBaseButtonPreset('semantic-filled', 'error').classes).toContain('button--danger')
    expect(getBaseButtonPreset('semantic-soft', 'warning').classes).toContain('button--warning')
  })
})
