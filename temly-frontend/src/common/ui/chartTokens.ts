import { ENTITY_PALETTE } from './entityPalette'
import { SEMANTIC_COLORS } from './semanticColors'
import type { TooltipComponentPositionCallback } from 'echarts'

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
export const CHART_OUTLINE_COLOR = '#252A32' as const
export const CHART_OUTLINE_STYLE = { borderColor: CHART_OUTLINE_COLOR, borderWidth: 1 } as const
export const CHART_NO_OUTLINE_STYLE = { borderWidth: 0 } as const
export const CHART_SEGMENT_SEPARATOR_STYLE = { borderColor: 'rgba(37, 42, 50, 0.25)', borderWidth: 1 } as const
export const CHART_SEGMENT_PAD_ANGLE = 1
export const CHART_TEXT_PRIMARY = '#E5EAF0' as const
export const CHART_TEXT = { color: '#C4CEDA', fontFamily: 'Manrope, sans-serif', fontSize: 13, fontWeight: 500 } as const
export const CHART_GRID = 'rgba(177, 193, 210, 0.16)'

export const CHART_TOOLTIP = {
  appendToBody: true,
  confine: false,
  enterable: true,
  backgroundColor: '#252A32',
  borderColor: CHART_OUTLINE_COLOR,
  textStyle: { ...CHART_TEXT, color: CHART_TEXT_PRIMARY },
  extraCssText: 'max-width:min(360px,calc(100vw - 16px));max-height:calc(100vh - 24px);overflow:auto;white-space:normal;overflow-wrap:anywhere;'
} as const

export function chartTooltipPosition(
  host: () => HTMLElement | null,
  placement: 'pointer' | 'beside' = 'pointer'
) {
  const position: TooltipComponentPositionCallback = (point, _params, _element, _rect, size) => {
    const bounds = host()?.getBoundingClientRect()
    if (!bounds) return point

    const gap = 12
    const [width, height] = size.contentSize
    const viewportWidth = document.documentElement.clientWidth
    const viewportHeight = document.documentElement.clientHeight
    let x = placement === 'beside' ? bounds.right + gap : bounds.left + point[0] + gap
    if (x + width > viewportWidth - gap) {
      x = placement === 'beside' ? bounds.left - width - gap : bounds.left + point[0] - width - gap
    }
    x = Math.max(gap, Math.min(x, viewportWidth - width - gap))

    const y = Math.max(gap, Math.min(bounds.top + point[1] - height / 2, viewportHeight - height - gap))
    return [x - bounds.left, y - bounds.top]
  }

  return position
}
