import { UI_KIT_ENTITY_PALETTE } from './uiKitEntityPalette'
import { UI_KIT_SEMANTIC_COLORS } from './uiKitSemanticColors'

export const UI_KIT_CHART_BLUE = ['#5BB4F1', '#397FC3', '#73C1F4', '#478FD0'] as const
export const UI_KIT_CHART_ACCENTS = {
  total: UI_KIT_CHART_BLUE[0],
  average: UI_KIT_ENTITY_PALETTE.COLOR_03,
  projects: UI_KIT_CHART_BLUE[0],
  growth: UI_KIT_ENTITY_PALETTE.COLOR_06,
  clients: UI_KIT_ENTITY_PALETTE.COLOR_08,
  pulse: UI_KIT_ENTITY_PALETTE.COLOR_13,
  running: UI_KIT_SEMANTIC_COLORS.success
} as const
export const UI_KIT_CHART_OUTLINE_COLOR = '#363E49' as const
export const UI_KIT_CHART_OUTLINE_STYLE = { borderColor: UI_KIT_CHART_OUTLINE_COLOR, borderWidth: 1 } as const
export const UI_KIT_CHART_NO_OUTLINE_STYLE = { borderWidth: 0 } as const
export const UI_KIT_CHART_SEGMENT_PAD_ANGLE = 1
export const UI_KIT_CHART_TEXT_PRIMARY = '#E5EAF0' as const
export const UI_KIT_CHART_TEXT = { color: '#C4CEDA', fontFamily: 'Manrope, sans-serif', fontSize: 13, fontWeight: 500 } as const
export const UI_KIT_CHART_GRID = 'rgba(177, 193, 210, 0.16)'
