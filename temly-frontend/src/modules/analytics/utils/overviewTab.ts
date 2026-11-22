export type OverviewTab = 'live' | 'period'

/**
 * Вкладка страницы «Обзор» по значению из адреса (?tab=).
 * «Сейчас» доступна только тем, кто видит Лайв; во всех остальных случаях — «Период».
 */
export function resolveOverviewTab(raw: unknown, canViewLive: boolean): OverviewTab {
  return raw === 'live' && canViewLive ? 'live' : 'period'
}
