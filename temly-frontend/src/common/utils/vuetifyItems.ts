import type { PaletteColor } from '@/common/types/colors'

// Пункт выпадающего списка: запись клиента, проекта, тега или служебный заголовок «В архиве»
export interface SelectOption {
  id?: number
  name?: string
  color?: PaletteColor
  clientColor?: PaletteColor
  isHeader?: boolean
}

// Vuetify передаёт в слоты элемент списка, у которого исходная запись лежит в поле raw.
// Для простых списков элемент может быть самой записью, поэтому берём raw, если он есть.
export function getVuetifyRaw<T>(item: unknown): T {
  if (typeof item === 'object' && item !== null && 'raw' in item && item.raw) {
    return item.raw as T
  }
  return item as T
}
