import dayjs from 'dayjs'
import 'dayjs/locale/ru'
import isoWeek from 'dayjs/plugin/isoWeek'
import isToday from 'dayjs/plugin/isToday'
import isYesterday from 'dayjs/plugin/isYesterday'
import customParseFormat from 'dayjs/plugin/customParseFormat'
import isBetween from 'dayjs/plugin/isBetween'
import { i18n } from '@/common/locales'

const { t } = i18n.global

import type { TimeEntryResponse, TimerWeekResponse } from '@/modules/tracker/types'

dayjs.extend(isoWeek)
dayjs.extend(isToday)
dayjs.extend(isYesterday)
dayjs.extend(customParseFormat)
dayjs.extend(isBetween)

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

export function formatTimeRange(startTime: string, endTime: string | null): string {
  const start = dayjs(startTime).format('HH:mm')
  if (!endTime) return `${start} – ${t('tracker.now')}`
  const end = dayjs(endTime).format('HH:mm')
  return `${start} – ${end}`
}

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

// Плоский список записей (нужен для проверки пересечений при ручном вводе)
export function flattenWeek(week?: TimerWeekResponse): TimeEntryResponse[] {
  if (!week) return []
  return week.days.flatMap(day => day.groups.flatMap(g => g.entries))
}

export function hasTimeOverlap(
  entryId: number,
  startIso: string,
  endIso: string,
  allEntries: TimeEntryResponse[]
): boolean {
  const targetStart = dayjs(startIso).valueOf()
  const targetEnd = dayjs(endIso).valueOf()

  if (targetEnd <= targetStart) return true

  return allEntries.some((entry) => {
    if (entry.id === entryId || !entry.endTime) return false
    const existingStart = dayjs(entry.startTime).valueOf()
    const existingEnd = dayjs(entry.endTime).valueOf()
    return Math.max(targetStart, existingStart) < Math.min(targetEnd, existingEnd)
  })
}

export function isValidTimeRange(startIso: string, endIso: string): boolean {
  const start = dayjs(startIso).valueOf()
  const end = dayjs(endIso).valueOf()
  return end > start
}
