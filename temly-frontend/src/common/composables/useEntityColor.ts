import { inject, type InjectionKey } from 'vue'
import type { PaletteColor } from '@/common/types/colors'
import { getPaletteColorHex } from '@/common/utils/colors'
import { ENTITY_PALETTE } from '@/common/ui/entityPalette'

export const entityColorPaletteKey: InjectionKey<Readonly<Record<PaletteColor, string>>> = Symbol('entity-color-palette')

export function useEntityColor() {
  return (color: PaletteColor | null | undefined) => color ? ENTITY_PALETTE[color] ?? getPaletteColorHex(color) : getPaletteColorHex(null)
}

export function useEntityPalette() {
  return inject(entityColorPaletteKey, null)
}
