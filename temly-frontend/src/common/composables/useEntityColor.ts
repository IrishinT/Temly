import { inject, type InjectionKey } from 'vue'
import type { PaletteColor } from '@/common/types/colors'
import { getPaletteColorHex } from '@/common/utils/colors'

export const entityColorPaletteKey: InjectionKey<Readonly<Record<PaletteColor, string>>> = Symbol('entity-color-palette')

export function useEntityPalette() {
  return inject(entityColorPaletteKey, null)
}

export function useEntityColor() {
  const palette = useEntityPalette()
  return (color: PaletteColor | null | undefined) => color ? palette?.[color] ?? getPaletteColorHex(color) : getPaletteColorHex(null)
}
