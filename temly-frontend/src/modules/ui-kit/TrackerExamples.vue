<script setup lang="ts">
import { computed, provide, ref } from 'vue'
import { useIntervalFn, useTimestamp } from '@vueuse/core'
import dayjs from 'dayjs'
import { calcDurationSeconds } from '@/modules/tracker/utils/timeInput'
import { groupEntriesByDay } from '@/modules/analytics/utils/entriesByDay'
import type { CreateTagRequest, TagResponse } from '@/modules/tags/types'
import ActiveTimer from '@/modules/tracker/components/ActiveTimer.vue'
import EditedMarker from '@/modules/tracker/components/EditedMarker.vue'
import TimeEntryAuditExamples from './TimeEntryAuditExamples.vue'
import HistorySection from '@/modules/tracker/components/HistorySection.vue'
import { timeEntryOptionsKey } from '@/modules/tracker/utils/entryContext'
import type {
  CreateTimeEntryRequest, StartTimerRequest, SuggestedTask, TimeEntryResponse, UpdateTimeEntryRequest
} from '@/modules/tracker/types'
import { demoProjects, demoTags, today } from './demoData'

const projects = demoProjects.filter(project => !project.isArchived)
const tagCatalog = [...demoTags]
const tags = ref(tagCatalog)
const weekOffset = ref(0)
const entries = ref<TimeEntryResponse[]>([])
const manualOverlap = ref(false)
const activeEntry = ref<TimeEntryResponse | null>(null)
const now = useTimestamp({ scheduler: update => useIntervalFn(update, 1000) })
let nextEntryId = 1
const manualConflictStart = dayjs().subtract(1, 'hour').minute(0).second(0).millisecond(0)
const manualConflictEnd = dayjs().minute(0).second(0).millisecond(0)

const week = computed(() => today.add(weekOffset.value, 'week').startOf('isoWeek'))
const days = computed(() => groupEntriesByDay(entries.value.filter(entry => dayjs(entry.startTime).isSame(week.value, 'isoWeek'))))
const seconds = computed(() => days.value.reduce((sum, day) => sum + day.totalDurationSeconds, 0))
const weekSummary = computed(() => ({
  startDate: week.value.format('YYYY-MM-DD'),
  endDate: week.value.endOf('isoWeek').format('YYYY-MM-DD'),
  weekTotalDurationSeconds: seconds.value,
  days: days.value
}))
const manualConflicts = computed(() => manualOverlap.value ? [{
  id: -1,
  description: 'Существующая запись',
  startTime: manualConflictStart.toISOString(),
  originalStartTime: manualConflictStart.toISOString(),
  endTime: manualConflictEnd.toISOString(),
  duration: 3600,
  projectId: 1,
  projectName: projects[0]?.name ?? null,
  clientId: projects[0]?.clientId ?? null,
  clientName: projects[0]?.clientName ?? null,
  clientColor: projects[0]?.clientColor ?? null,
  tags: []
}] : entries.value)

provide(timeEntryOptionsKey, { projects, tags: tags.value })
provide('recentTasks', ref<SuggestedTask[]>(projects.slice(0, 3).map(project => ({
  rawDescription: project.name, projectId: project.id, projectName: project.name, clientId: project.clientId,
  clientName: project.clientName, clientColor: project.clientColor, tagIds: [1], tags: demoTags.slice(0, 1)
}))))

function createTag(payload: CreateTagRequest): TagResponse {
  const tag = { ...payload, id: tags.value.length + 1 }
  tags.value.push(tag)
  return tag
}

function applyChanges(entry: TimeEntryResponse, data: UpdateTimeEntryRequest) {
  if (data.description !== undefined) entry.description = data.description
  if (data.projectId !== undefined) {
    const project = projects.find(item => item.id === data.projectId)
    entry.projectId = project?.id ?? null
    entry.projectName = project?.name ?? null
    entry.clientId = project?.clientId ?? null
    entry.clientName = project?.clientName ?? null
    entry.clientColor = project?.clientColor ?? null
  }
  if (data.tagIds !== undefined) entry.tags = tags.value.filter(tag => data.tagIds?.includes(tag.id))
  if (data.startTime) entry.startTime = data.startTime
  if (data.endTime !== undefined) entry.endTime = data.endTime
  entry.duration = entry.endTime ? calcDurationSeconds(entry.startTime, entry.endTime) : null
  entry.durationSeconds = entry.duration ?? undefined
}

function newEntry(input: StartTimerRequest, startTime: string, endTime: string | null): TimeEntryResponse {
  const entry: TimeEntryResponse = {
    id: nextEntryId++, description: null, startTime, originalStartTime: startTime, endTime, duration: null, projectId: null, projectName: null,
    clientId: null, clientName: null, clientColor: null, tags: []
  }
  applyChanges(entry, input)
  return entry
}

const timer = {
  get activeEntry() { return activeEntry.value },
  get isRunning() { return activeEntry.value !== null },
  get elapsedSeconds() {
    return activeEntry.value ? Math.max(0, Math.floor((now.value - Date.parse(activeEntry.value.startTime)) / 1000)) : 0
  },
  async start(input: StartTimerRequest) {
    activeEntry.value = newEntry(input, new Date().toISOString(), null)
    return activeEntry.value
  },
  async stop() {
    const entry = activeEntry.value
    if (!entry) throw new Error('Таймер уже остановлен')
    applyChanges(entry, { endTime: new Date().toISOString() })
    entries.value.push(entry)
    activeEntry.value = null
    return entry
  },
  async updateActive(input: UpdateTimeEntryRequest) {
    if (activeEntry.value) applyChanges(activeEntry.value, input)
  }
}

function addTimeEntry(input: CreateTimeEntryRequest) {
  entries.value.push({ ...newEntry(input, input.startTime, input.endTime), isManual: true })
}

function updateEntry({ id, data }: { id: number; data: UpdateTimeEntryRequest }) {
  const entry = entries.value.find(item => item.id === id)
  if (entry) applyChanges(entry, data)
}

function startFromEntry(entry: TimeEntryResponse) {
  if (!timer.isRunning) void timer.start({
    description: entry.description, projectId: entry.projectId, tagIds: entry.tags.map(tag => tag.id)
  })
}

const sample = { description: 'Подготовка плана', projectId: 1, tagIds: [1, 3] }
for (const [hour, duration] of [[9, 40], [11, 25]] as const) {
  const start = today.hour(hour).minute(0).second(0)
  addTimeEntry({ ...sample, startTime: start.toISOString(), endTime: start.add(duration, 'minute').toISOString() })
}
</script>

<template>
  <div class="d-flex flex-column ga-4">
    <div class="ui-kit-choice-control ui-kit-choice-card">
      <v-switch v-model="manualOverlap" label="Показать пересечение в ручном режиме" color="primary" density="compact" hide-details />
    </div>
    <ActiveTimer
      :timer="timer"
      :all-entries="manualConflicts"
      :projects="projects"
      :tags="tags"
      :max-tags="4"
      :create-tag="createTag"
      :create-entry="addTimeEntry"
    />
    <HistorySection
      :target-date="week.toDate()"
      :week-summary="weekSummary"
      :is-loading="false"
      @change-date="weekOffset = dayjs($event).startOf('isoWeek').diff(today.startOf('isoWeek'), 'week')"
      @update="updateEntry"
      @continue="startFromEntry"
      @delete-entry="entries = entries.filter(entry => entry.id !== $event.id)"
      @delete-group="entries = entries.filter(entry => !$event.entries.some(item => item.id === entry.id))"
      @update-group-project="$event.group.entries.forEach(entry => updateEntry({ id: entry.id, data: { projectId: $event.projectId } }))"
      @update-group-description="$event.group.entries.forEach(entry => updateEntry({ id: entry.id, data: { description: $event.description } }))"
      @update-group-task="$event.group.entries.forEach(entry => updateEntry({ id: entry.id, data: { description: $event.task.rawDescription, projectId: $event.task.projectId, tagIds: $event.task.tagIds } }))"
      @update-group-tags="$event.group.entries.forEach(entry => updateEntry({ id: entry.id, data: { tagIds: $event.tagIds } }))"
    />
    <div class="d-flex align-center ga-2">
      <EditedMarker name="Алексей Смирнов" :at="today.toISOString()" />
      <span>Метка правки записи</span>
    </div>

    <TimeEntryAuditExamples />
  </div>
</template>
