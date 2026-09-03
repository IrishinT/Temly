import dayjs from 'dayjs'
import 'dayjs/locale/ru'
import isoWeek from 'dayjs/plugin/isoWeek'
import isToday from 'dayjs/plugin/isToday'
import isYesterday from 'dayjs/plugin/isYesterday'
import customParseFormat from 'dayjs/plugin/customParseFormat'
import isBetween from 'dayjs/plugin/isBetween'
import { i18n } from '@/common/locales'

const { t } = i18n.global

import type { TimeEntryResponse, HistoryDayGroup, HistoryEntryGroup, WeekSummary } from '@/modules/tracker/types'

// Инициализация плагинов и русской локали
dayjs.extend(isoWeek)
dayjs.extend(isToday)
dayjs.extend(isYesterday)
dayjs.extend(customParseFormat)
dayjs.extend(isBetween)

/**
 * Возвращает границы ISO-недели (Пн 00:00:00 — Вс 23:59:59) для заданной даты
 */
export function getWeekBounds(targetDate: Date | string | dayjs.Dayjs = new Date()) {
  const current = dayjs(targetDate)
  const start = current.startOf('isoWeek')
  const end = current.endOf('isoWeek')

  const startLabel = start.format('D MMM')
  const endLabel = end.format('D MMM YYYY')

  return {
    start,
    end,
    startDateIso: start.toISOString(),
    endDateIso: end.toISOString(),
    weekLabel: `${startLabel} — ${endLabel}`
  }
}

/**
 * Форматирует секунды в точный формат времени HH:mm:ss (например: "01:25:40")
 */
export function formatDurationClock(sec: number | null | undefined): string {
  if (sec == null || sec <= 0) return '00:00:00'
  const h = Math.floor(sec / 3600)
  const m = Math.floor((sec % 3600) / 60)
  const s = sec % 60

  const hh = h.toString().padStart(2, '0')
  const mm = m.toString().padStart(2, '0')
  const ss = s.toString().padStart(2, '0')

  return `${hh}:${mm}:${ss}`
}

/**
 * Форматирует суммарное время для заголовков (например: "34ч 15м" или "45м")
 */
export function formatSummaryDuration(sec: number | null | undefined): string {
  const mShort = t('tracker.minuteShort')
  const hShort = t('tracker.hourShort')

  if (sec == null || sec <= 0) return `0${mShort}`
  const h = Math.floor(sec / 3600)
  const m = Math.floor((sec % 3600) / 60)

  if (h > 0) {
    return `${h}${hShort} ${m > 0 ? `${m}${mShort}` : ''}`.trim()
  }
  return `${m}${mShort}`
}

/**
 * Форматирует интервал времени (например: "10:00 – 11:30")
 */
export function formatTimeRange(startTime: string, endTime: string | null): string {
  const start = dayjs(startTime).format('HH:mm')
  if (!endTime) return `${start} – ${t('tracker.now')}`
  const end = dayjs(endTime).format('HH:mm')
  return `${start} – ${end}`
}

/**
 * Форматирует читаемый заголовок дня
 */
export function formatDayTitle(dateStr: string): string {
  const d = dayjs(dateStr)
  if (d.isToday()) {
    return `${t('tracker.today')}, ${d.format('D MMMM')}`
  }
  if (d.isYesterday()) {
    return `${t('tracker.yesterday')}, ${d.format('D MMMM')}`
  }
  return d.format('dd, D MMMM YYYY')
}

/**
 * Основная функция сборки структуры за неделю (Clockify grouping)
 *
 * @param entries Список завершенных записей
 * @param targetDate Любая дата внутри целевой недели
 */
export function buildWeekStructure(
  entries: TimeEntryResponse[],
  targetDate: Date | string = new Date()
): WeekSummary {
  const bounds = getWeekBounds(targetDate)

  // 1. Фильтруем записи: исключаем активные (без endTime) и записи вне недели по дате старта
  const completedEntries = entries.filter((entry) => {
    if (!entry.endTime) return false
    const entryStart = dayjs(entry.startTime)
    return (
      entryStart.isSame(bounds.start) ||
      entryStart.isSame(bounds.end) ||
      entryStart.isBetween(bounds.start, bounds.end, null, '[]')
    )
  })

  // 2. Группируем по дням (ключ: YYYY-MM-DD)
  const daysMap = new Map<string, TimeEntryResponse[]>()

  for (const entry of completedEntries) {
    const dayKey = dayjs(entry.startTime).format('YYYY-MM-DD')
    if (!daysMap.has(dayKey)) {
      daysMap.set(dayKey, [])
    }
    daysMap.get(dayKey)!.push(entry)
  }

  let weekTotalDuration = 0
  const days: HistoryDayGroup[] = []

  // 3. Обрабатываем каждый день
  for (const [dateKey, dayEntries] of daysMap.entries()) {
    let dayTotalDuration = 0
    const entryGroupsMap = new Map<string, HistoryEntryGroup>()

    // Сортируем записи дня по времени старта от новых к старым
    dayEntries.sort((a, b) => dayjs(b.startTime).valueOf() - dayjs(a.startTime).valueOf())

    for (const entry of dayEntries) {
      const duration = entry.duration ?? 0
      dayTotalDuration += duration
      weekTotalDuration += duration

      // Ключ группировки одинаковых задач внутри одного дня
      const groupKey = `${(entry.description ?? '').trim().toLowerCase()}:::${entry.projectId ?? 0}`

      if (!entryGroupsMap.has(groupKey)) {
        entryGroupsMap.set(groupKey, {
          groupKey,
          description: entry.description,
          projectId: entry.projectId,
          projectName: entry.projectName,
          totalDuration: 0,
          items: []
        })
      }

      const group = entryGroupsMap.get(groupKey)!
      group.totalDuration += duration
      group.items.push(entry)
    }

    days.push({
      dateKey,
      dayTitle: formatDayTitle(dateKey),
      totalDuration: dayTotalDuration,
      entryGroups: Array.from(entryGroupsMap.values())
    })
  }

  // Сортируем дни недели от самых свежих к старым
  days.sort((a, b) => dayjs(b.dateKey).valueOf() - dayjs(a.dateKey).valueOf())

  return {
    startDate: bounds.startDateIso,
    endDate: bounds.endDateIso,
    weekLabel: bounds.weekLabel,
    totalDuration: weekTotalDuration,
    days
  }
}

/**
 * Валидатор: проверяет, не пересекается ли интервал с существующими записями
 *
 * @param entryId ID текущей записи (при редактировании, чтобы не сравнивать саму с собой)
 * @param startIso Новое время старта в ISO
 * @param endIso Новое время конца в ISO
 * @param allEntries Все доступные записи
 * @returns true, если есть наложение; false, если интервал свободен
 */
export function hasTimeOverlap(
  entryId: number,
  startIso: string,
  endIso: string,
  allEntries: TimeEntryResponse[]
): boolean {
  const targetStart = dayjs(startIso).valueOf()
  const targetEnd = dayjs(endIso).valueOf()

  if (targetEnd <= targetStart) {
    return true // Конец не может быть раньше или равен началу
  }

  return allEntries.some((entry) => {
    // Не проверяем с собой и с незавершенными записями
    if (entry.id === entryId || !entry.endTime) return false

    const existingStart = dayjs(entry.startTime).valueOf()
    const existingEnd = dayjs(entry.endTime).valueOf()

    // Условие пересечения двух интервалов [A, B] и [C, D]:
    // Пересекаются, если max(A, C) < min(B, D)
    return Math.max(targetStart, existingStart) < Math.min(targetEnd, existingEnd)
  })
}

/**
 * Проверяет корректность интервала: время окончания должно быть строго позже начала
 */
export function isValidTimeRange(startIso: string, endIso: string): boolean {
  const start = dayjs(startIso).valueOf()
  const end = dayjs(endIso).valueOf()
  return end > start
}