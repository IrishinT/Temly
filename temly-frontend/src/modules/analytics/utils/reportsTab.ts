export type ReportsTab = 'summary' | 'entries' | 'export'

/**
 * Вкладка страницы «Отчёты» по значению из адреса (?tab=).
 * Неизвестное значение или вкладка, недоступная пользователю, дают первую из доступных.
 */
export function resolveReportsTab(raw: unknown, available: readonly ReportsTab[]): ReportsTab {
  return available.find(tab => tab === raw) ?? available[0]!
}
