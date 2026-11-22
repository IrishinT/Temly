import dayjs from 'dayjs'
import type { TimeEntryResponse, TimerDayGroupDto, TimerEntryGroupDto } from '@/modules/tracker/types'

/**
 * Плоский список записей в структуру «день → группы», которую понимают компоненты трекера.
 * Правила совпадают с бэкендом (WeekSummaryCalculator): день — по дате начала в локальном времени,
 * группа — по участнику, описанию и проекту, теги группы берутся у первой записи группы.
 * Участник входит в ключ, чтобы записи разных людей не попадали в одну группу.
 * Дни идут от новых к старым, группы — в порядке первого появления.
 */
export function groupEntriesByDay(entries: TimeEntryResponse[]): TimerDayGroupDto[] {
  const days = new Map<string, TimerDayGroupDto>()
  // Индекс групп по дате и ключу группы, чтобы не искать группу перебором
  const groupIndex = new Map<string, Map<string, TimerEntryGroupDto>>()

  for (const entry of entries) {
    const start = dayjs(entry.startTime)
    const date = start.format('YYYY-MM-DD')
    const duration = entry.durationSeconds ?? entry.duration ?? 0

    let day = days.get(date)
    if (!day) {
      day = { date, dayOfWeek: start.isoWeekday(), totalDurationSeconds: 0, groups: [] }
      days.set(date, day)
      groupIndex.set(date, new Map())
    }
    day.totalDurationSeconds += duration

    const groupKey = `${entry.userId ?? 'none'}|${entry.projectId ?? 'none'}|${entry.description ?? ''}`
    const dayGroups = groupIndex.get(date)!
    let group = dayGroups.get(groupKey)
    if (!group) {
      group = {
        groupKey,
        description: entry.description,
        projectId: entry.projectId,
        projectName: entry.projectName,
        clientId: entry.clientId,
        clientName: entry.clientName,
        clientColor: entry.clientColor,
        tags: entry.tags,
        totalDurationSeconds: 0,
        entries: [],
        isProjectArchived: entry.isProjectArchived,
        userId: entry.userId,
        userName: entry.userName
      }
      dayGroups.set(groupKey, group)
      day.groups.push(group)
    }
    group.totalDurationSeconds += duration
    group.entries.push(entry)
  }

  return [...days.values()].sort((a, b) => b.date.localeCompare(a.date))
}
