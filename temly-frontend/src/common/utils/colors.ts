import type { PaletteColor } from '@/common/types/colors'

export const NO_ENTITY_COLOR = '#64748b'

export const PALETTE_MAP: Record<PaletteColor, string> = {
  COLOR_01: '#ef4444', COLOR_02: '#f97316', COLOR_03: '#f59e0b', COLOR_04: '#eab308',
  COLOR_05: '#84cc16', COLOR_06: '#22c55e', COLOR_07: '#10b981', COLOR_08: '#14b8a6',
  COLOR_09: '#06b6d4', COLOR_10: '#0ea5e9', COLOR_11: '#3b82f6', COLOR_12: '#6366f1',
  COLOR_13: '#8b5cf6', COLOR_14: '#a855f7', COLOR_15: '#d946ef', COLOR_16: '#ec4899'
}

export function getPaletteColorHex(color: PaletteColor | null | undefined): string {
  if (!color) return NO_ENTITY_COLOR
  return PALETTE_MAP[color] || NO_ENTITY_COLOR
}

export function isPaletteColor(value: unknown): value is PaletteColor {
  return typeof value === 'string' && Object.hasOwn(PALETTE_MAP, value)
}

export function pickColorForName(name: string): PaletteColor {
  const keys = Object.keys(PALETTE_MAP) as PaletteColor[]
  const hash = name.split('').reduce((acc, char) => acc + char.charCodeAt(0), 0)
  return keys[hash % keys.length]
}

// Новая утилита для полупрозрачных фонов бейджей
export function hexToRgba(hex: string, alpha: number) {
  const r = parseInt(hex.slice(1, 3), 16)
  const g = parseInt(hex.slice(3, 5), 16)
  const b = parseInt(hex.slice(5, 7), 16)
  return `rgba(${r}, ${g}, ${b}, ${alpha})`
}
