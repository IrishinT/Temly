import { describe, expect, it } from 'vitest'
import { getUiKitButtonPreset } from '@/common/components/uiKitButtonPreset'

describe('UI-kit button public presets', () => {
  it('maps regular variants to the approved Vuetify variant and central class', () => {
    expect(getUiKitButtonPreset('primary')).toEqual({ vuetifyVariant: 'flat', classes: ['ui-kit-primary-action'] })
    expect(getUiKitButtonPreset('secondary')).toEqual({
      vuetifyVariant: 'tonal',
      classes: ['ui-kit-secondary-action', 'ui-kit-secondary-neutral']
    })
    expect(getUiKitButtonPreset('outlined')).toEqual({ vuetifyVariant: 'outlined', classes: ['ui-kit-outlined-action'] })
    expect(getUiKitButtonPreset('ghost')).toEqual({ vuetifyVariant: 'text', classes: ['ui-kit-ghost-action'] })
  })

  it('requires a semantic tone and maps error to the existing danger token', () => {
    expect(() => getUiKitButtonPreset('semantic-filled')).toThrow('semantic is required')
    expect(getUiKitButtonPreset('semantic-filled', 'error').classes).toContain('ui-kit-semantic-danger')
    expect(getUiKitButtonPreset('semantic-soft', 'warning').classes).toContain('ui-kit-semantic-warning')
  })
})
