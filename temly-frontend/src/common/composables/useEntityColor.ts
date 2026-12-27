import type { PaletteColor } from '@/common/types/colors'
import { getPaletteColorHex } from '@/common/utils/colors'
import { ENTITY_PALETTE } from '@/common/ui/entityPalette'

export function useEntityColor() {
  return (color: PaletteColor | null | undefined) => color ? ENTITY_PALETTE[color] ?? getPaletteColorHex(color) : getPaletteColorHex(null)
}
