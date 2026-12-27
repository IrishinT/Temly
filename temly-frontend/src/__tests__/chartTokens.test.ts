import { afterEach, describe, expect, it, vi } from 'vitest'
import { chartTooltipPosition, CHART_NO_OUTLINE_STYLE, CHART_SEGMENT_SEPARATOR_STYLE, CHART_TOOLTIP } from '@/common/ui/chartTokens'

afterEach(() => vi.unstubAllGlobals())

describe('chart tokens', () => {
  it('uses a translucent divider for stacked bars while plain bars stay unoutlined', () => {
    expect(CHART_SEGMENT_SEPARATOR_STYLE).toEqual({ borderColor: 'rgba(37, 42, 50, 0.25)', borderWidth: 1 })
    expect(CHART_NO_OUTLINE_STYLE).toEqual({ borderWidth: 0 })
  })

  it('renders shared tooltips outside the chart and wraps long text', () => {
    expect(CHART_TOOLTIP).toMatchObject({ appendToBody: true, confine: false })
    expect(CHART_TOOLTIP.extraCssText).toContain('max-height:calc(100vh - 24px)')
    expect(CHART_TOOLTIP.extraCssText).toContain('overflow-wrap:anywhere')
  })

  it('moves a tooltip to the free side and keeps it within viewport bounds', () => {
    vi.stubGlobal('document', { documentElement: { clientWidth: 800, clientHeight: 600 } })
    const host = { getBoundingClientRect: () => ({ left: 600, top: 450, right: 768 }) } as HTMLElement
    const position = chartTooltipPosition(() => host, 'beside')
    const [x, y] = position([80, 120], [], null, null, {
      contentSize: [220, 200],
      viewSize: [800, 600]
    }) as number[]

    expect([600 + Number(x), 450 + Number(y)]).toEqual([368, 388])
  })
})
