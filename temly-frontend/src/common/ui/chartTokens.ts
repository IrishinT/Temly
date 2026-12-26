import { ENTITY_PALETTE } from './entityPalette'
import { SEMANTIC_COLORS } from './semanticColors'

export const CHART_BLUE = ['#5BB4F1', '#397FC3', '#73C1F4', '#478FD0'] as const
export const CHART_ACCENTS = {
  total: CHART_BLUE[0],
  average: ENTITY_PALETTE.COLOR_03,
  projects: CHART_BLUE[0],
  growth: ENTITY_PALETTE.COLOR_06,
  clients: ENTITY_PALETTE.COLOR_08,
  pulse: ENTITY_PALETTE.COLOR_13,
  running: SEMANTIC_COLORS.success
} as const
export const CHART_OUTLINE_COLOR = '#363E49' as const
export const CHART_OUTLINE_STYLE = { borderColor: CHART_OUTLINE_COLOR, borderWidth: 1 } as const
export const CHART_NO_OUTLINE_STYLE = { borderWidth: 0 } as const
export const CHART_SEGMENT_PAD_ANGLE = 1
export const CHART_TEXT_PRIMARY = '#E5EAF0' as const
export const CHART_TEXT = { color: '#C4CEDA', fontFamily: 'Manrope, sans-serif', fontSize: 13, fontWeight: 500 } as const
export const CHART_GRID = 'rgba(177, 193, 210, 0.16)'
