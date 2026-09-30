import type { PaletteColor } from '@/common/types/colors'

// Нейтральный цвет для сущностей без клиента/тега/проекта
export const NO_ENTITY_COLOR = '#64748b' // slate-500

// Карта цветов (16 контрастных оттенков, адаптированных под тёмную тему)
export const PALETTE_MAP: Record<PaletteColor, string> = {
  COLOR_01: '#ef4444', // Красный
  COLOR_02: '#f97316', // Оранжевый
  COLOR_03: '#f59e0b', // Янтарный
  COLOR_04: '#eab308', // Желтый
  COLOR_05: '#84cc16', // Лаймовый
  COLOR_06: '#22c55e', // Зеленый
  COLOR_07: '#10b981', // Изумрудный
  COLOR_08: '#14b8a6', // Бирюзовый
  COLOR_09: '#06b6d4', // Циан
  COLOR_10: '#0ea5e9', // Голубой
  COLOR_11: '#3b82f6', // Синий
  COLOR_12: '#6366f1', // Индиго
  COLOR_13: '#8b5cf6', // Фиолетовый
  COLOR_14: '#a855f7', // Пурпурный
  COLOR_15: '#d946ef', // Фуксия
  COLOR_16: '#ec4899'  // Розовый
}

/**
 * Безопасное получение HEX-кода из enum'а
 * @param color Значение цвета из БД (например, 'COLOR_01')
 * @returns Строка с HEX-кодом (например, '#ef4444')
 */
export function getPaletteColorHex(color: PaletteColor | null | undefined): string {
  if (!color) return NO_ENTITY_COLOR
  return PALETTE_MAP[color] || NO_ENTITY_COLOR
}