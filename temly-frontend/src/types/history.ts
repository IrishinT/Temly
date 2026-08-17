import type { TimeEntryResponse } from './api'

/**
 * Группа одинаковых записей внутри одного дня (Clockify-style)
 * Если items.length === 1 — отображается как обычная строка.
 * Если items.length > 1 — строка-аккордеон с суммарным временем.
 */
export interface HistoryEntryGroup {
  groupKey: string                  // Уникальный ключ: "${description}:::${projectId}"
  description: string | null
  projectId: number | null
  projectName: string | null
  totalDuration: number             // Сумма секунд всех под-записей
  items: TimeEntryResponse[]        // Отдельные тайм-слоты
}

/**
 * Группа за календарный день
 */
export interface HistoryDayGroup {
  dateKey: string                   // "YYYY-MM-DD"
  dayTitle: string                  // "Сегодня, 17 авг.", "Вчера, 16 авг." или "Пн, 10 авг. 2026"
  totalDuration: number             // Сумма секунд за весь день
  entryGroups: HistoryEntryGroup[]  // Сгруппированные задачи дня
}

/**
 * Сводка за выбранную неделю
 */
export interface WeekSummary {
  startDate: string                 // ISO-строка начала недели (Пн, 00:00:00)
  endDate: string                   // ISO-строка конца недели (Вс, 23:59:59)
  weekLabel: string                 // "10 авг. — 16 авг. 2026"
  totalDuration: number             // Суммарное время за неделю (в секундах)
  days: HistoryDayGroup[]           // Список дней от самых свежих к старым
}