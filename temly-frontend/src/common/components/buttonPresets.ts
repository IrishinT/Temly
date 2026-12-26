export type BaseButtonKind = 'primary' | 'secondary' | 'outlined' | 'ghost' | 'semantic-filled' | 'semantic-soft' | 'semantic-outlined'
export type ButtonSemantic = 'success' | 'warning' | 'error'

const regularPresets = {
  primary: { vuetifyVariant: 'flat', classes: ['button--primary-filled'] },
  secondary: { vuetifyVariant: 'tonal', classes: ['button--secondary', 'button--secondary-neutral'] },
  outlined: { vuetifyVariant: 'outlined', classes: ['button--outlined'] },
  ghost: { vuetifyVariant: 'text', classes: ['button--ghost'] }
} as const

const semanticVariants = {
  'semantic-filled': { vuetifyVariant: 'flat', classes: ['button--semantic', 'button--semantic-filled', 'button--semantic-filled-balanced'] },
  'semantic-soft': { vuetifyVariant: 'tonal', classes: ['button--semantic', 'button--semantic-soft'] },
  'semantic-outlined': { vuetifyVariant: 'outlined', classes: ['button--semantic', 'button--semantic-outlined'] }
} as const

export function getBaseButtonPreset(kind: BaseButtonKind, semantic?: ButtonSemantic) {
  if (kind in regularPresets) return regularPresets[kind as keyof typeof regularPresets]
  if (!semantic) throw new Error(`BaseButton: semantic is required for ${kind}`)

  const toneClass = semantic === 'error' ? 'button--danger' : `button--${semantic}`
  return { ...semanticVariants[kind as keyof typeof semanticVariants], classes: [...semanticVariants[kind as keyof typeof semanticVariants].classes, toneClass] }
}
