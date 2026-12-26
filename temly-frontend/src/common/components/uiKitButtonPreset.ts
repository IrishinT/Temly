export type UiKitButtonKind = 'primary' | 'secondary' | 'outlined' | 'ghost' | 'semantic-filled' | 'semantic-soft' | 'semantic-outlined'
export type UiKitSemantic = 'success' | 'warning' | 'error'

const regularPresets = {
  primary: { vuetifyVariant: 'flat', classes: ['ui-kit-primary-action'] },
  secondary: { vuetifyVariant: 'tonal', classes: ['ui-kit-secondary-action', 'ui-kit-secondary-neutral'] },
  outlined: { vuetifyVariant: 'outlined', classes: ['ui-kit-outlined-action'] },
  ghost: { vuetifyVariant: 'text', classes: ['ui-kit-ghost-action'] }
} as const

const semanticVariants = {
  'semantic-filled': { vuetifyVariant: 'flat', classes: ['ui-kit-semantic-action', 'ui-kit-semantic-filled', 'ui-kit-semantic-filled-balanced'] },
  'semantic-soft': { vuetifyVariant: 'tonal', classes: ['ui-kit-semantic-action', 'ui-kit-semantic-soft'] },
  'semantic-outlined': { vuetifyVariant: 'outlined', classes: ['ui-kit-semantic-action', 'ui-kit-semantic-outlined'] }
} as const

export function getUiKitButtonPreset(kind: UiKitButtonKind, semantic?: UiKitSemantic) {
  if (kind in regularPresets) return regularPresets[kind as keyof typeof regularPresets]
  if (!semantic) throw new Error(`UiKitButton: semantic is required for ${kind}`)

  const toneClass = semantic === 'error' ? 'ui-kit-semantic-danger' : `ui-kit-semantic-${semantic}`
  return { ...semanticVariants[kind as keyof typeof semanticVariants], classes: [...semanticVariants[kind as keyof typeof semanticVariants].classes, toneClass] }
}
