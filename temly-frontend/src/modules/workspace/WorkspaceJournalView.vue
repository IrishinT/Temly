<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import dayjs from 'dayjs'
import { api } from '@/common/api/client'
import { getApiErrorStatus } from '@/common/api/errors'
import DateRangePicker from '@/common/components/DateRangePicker.vue'
import { formatDurationClock } from '@/modules/tracker/utils/history'
import { useWorkspaceStore } from './stores/workspace'
import type { WorkspaceMemberResponse } from './types'

const eventGroups = {
  timeEntries: ['TIME_ENTRY_CREATED', 'TIME_ENTRY_DELETED'],
  projects: ['PROJECT_CREATED', 'PROJECT_DELETED'],
  clients: ['CLIENT_CREATED', 'CLIENT_DELETED'],
  members: ['MEMBER_ADDED', 'MEMBER_REMOVED', 'MEMBER_ROLE_CHANGED'],
  settings: ['WORKSPACE_SETTINGS_CHANGED']
} as const

type EventGroup = keyof typeof eventGroups
type EventType = (typeof eventGroups)[EventGroup][number]

const eventIcons: Record<EventType, string> = {
  TIME_ENTRY_CREATED: 'mdi-timer-outline',
  TIME_ENTRY_DELETED: 'mdi-timer-outline',
  PROJECT_CREATED: 'mdi-folder-outline',
  PROJECT_DELETED: 'mdi-folder-outline',
  CLIENT_CREATED: 'mdi-domain',
  CLIENT_DELETED: 'mdi-domain',
  MEMBER_ADDED: 'mdi-account-outline',
  MEMBER_REMOVED: 'mdi-account-outline',
  MEMBER_ROLE_CHANGED: 'mdi-account-outline',
  WORKSPACE_SETTINGS_CHANGED: 'mdi-cog-outline'
}

interface JournalEvent {
  id: number
  actorUserId: number | null
  actorName: string | null
  eventType: EventType
  subjectId: number | null
  details: Record<string, unknown> | null
  occurredAt: string
}

interface JournalPage {
  content: JournalEvent[]
  page: { number: number; size: number; totalPages: number; totalElements: number }
}

const PAGE_SIZE = 25
const { t, locale } = useI18n()
const workspace = useWorkspaceStore()
const dateRange = ref<[Date, Date] | null>(null)
const actorId = ref<number | null>(null)
const groups = ref<EventGroup[]>([])
const page = ref(1)
const pageCount = ref(0)
const knownActors = ref(new Map<number, string>())
const canView = computed(() => workspace.canViewWorkspaceJournal)
const dateTimeFormat = computed(() => new Intl.DateTimeFormat(locale.value, {
  dateStyle: 'medium', timeStyle: 'short'
}))
const period = computed(() => {
  if (!dateRange.value?.[0] || !dateRange.value[1]) return null
  return {
    from: dayjs(dateRange.value[0]).startOf('day').toISOString(),
    to: dayjs(dateRange.value[1]).endOf('day').toISOString()
  }
})
const periodLabel = computed(() => dateRange.value?.[0] && dateRange.value[1]
  ? new Intl.DateTimeFormat(locale.value, { dateStyle: 'short' }).formatRange(...dateRange.value)
  : t('workspaceJournal.defaultPeriod'))
const groupOptions = computed(() => (Object.keys(eventGroups) as EventGroup[])
  .map(value => ({ value, title: t('workspaceJournal.groups.' + value) })))
const eventTypes = computed(() => groups.value.slice().sort()
  .flatMap(group => [...eventGroups[group]]).join(','))

const { data: members } = useQuery({
  queryKey: computed(() => ['members', workspace.activeWorkspaceId]),
  queryFn: async () => (await api.get<WorkspaceMemberResponse[]>('/members')).data,
  enabled: canView
})

const query = useQuery({
  queryKey: computed(() => ['workspace-journal', workspace.activeWorkspaceId,
    {
      ...period.value,
      actorUserId: actorId.value ?? undefined,
      eventTypes: eventTypes.value || undefined,
      page: page.value - 1,
      size: PAGE_SIZE
    }
  ] as const),
  enabled: canView,
  queryFn: async ({ queryKey }) => (await api.get<JournalPage>('/workspace-activity', {
    params: queryKey[2]
  })).data,
  retry: (count, error) => getApiErrorStatus(error) !== 400 && count < 1
})

const events = computed(() => query.data.value?.content ?? [])
const pageInfo = computed(() => query.data.value?.page)
const firstRow = computed(() => pageInfo.value ? pageInfo.value.number * pageInfo.value.size + 1 : 0)
const actorOptions = computed(() => {
  const options = new Map(knownActors.value)
  for (const member of members.value ?? []) options.set(member.userId, member.userName || member.email)
  return [...options].map(([value, title]) => ({ title, value }))
    .sort((a, b) => a.title.localeCompare(b.title, locale.value))
})
const namesById = computed(() => new Map(actorOptions.value.map(({ value, title }) => [value, title])))

function resetFilters() {
  dateRange.value = null
  actorId.value = null
  groups.value = []
}

function resetPagination() {
  page.value = 1
  pageCount.value = 0
}

watch([period, actorId, eventTypes], resetPagination, { flush: 'sync' })
watch(() => workspace.activeWorkspaceId, () => {
  resetPagination()
  knownActors.value.clear()
  resetFilters()
}, { flush: 'sync' })
watch(events, (rows) => {
  for (const row of rows) {
    if (row.actorUserId != null) {
      knownActors.value.set(row.actorUserId, row.actorName || t('workspaceJournal.reference', { id: row.actorUserId }))
    }
  }
}, { immediate: true })
watch(pageInfo, (info) => {
  if (!info) return
  pageCount.value = info.totalPages
  const lastPage = Math.max(1, info.totalPages)
  if (page.value > lastPage) page.value = lastPage
}, { immediate: true })

const roleLabels = {
  OWNER: 'team.roleOwner', ADMIN: 'team.roleAdmin', MANAGER: 'team.roleManager', MEMBER: 'team.roleMember'
} as const

function roleLabel(value: unknown) {
  if (typeof value !== 'string' || !Object.hasOwn(roleLabels, value)) return ''
  return t(roleLabels[value as keyof typeof roleLabels])
}

function displaySettingValue(key: string, value: unknown): string {
  if (typeof value === 'boolean') return t(value ? 'workspaceJournal.enabled' : 'workspaceJournal.disabled')
  if (key === 'timeZone' && value == null) return t('settings.timeZoneDefault')
  if (key === 'companyCountry' && typeof value === 'string' && /^[A-Z]{2}$/.test(value)) {
    return new Intl.DisplayNames(locale.value, { type: 'region' }).of(value) ?? value
  }
  if (typeof value === 'string') return value
  if (typeof value === 'number') return new Intl.NumberFormat(locale.value).format(value)
  return t('workspaceJournal.unset')
}

function eventChanges({ details, eventType }: JournalEvent): { field: string; from: string | null; to: string | null; icon: string }[] {
  if (eventType === 'MEMBER_ROLE_CHANGED') {
    const from = roleLabel(details?.fromRole)
    const to = roleLabel(details?.toRole)
    return from && to ? [{ field: t('workspaceJournal.role'), from, to, icon: 'mdi-account-cog-outline' }] : []
  }
  if (eventType === 'WORKSPACE_SETTINGS_CHANGED' && Array.isArray(details?.changedKeys)) {
    return details.changedKeys.flatMap<{ field: string; from: string | null; to: string | null; icon: string }>((key: unknown) => {
      if (typeof key !== 'string') return []
      const field = t('workspaceJournal.fields.' + key)
      const change = details[key]
      if (change && typeof change === 'object' && 'from' in change && 'to' in change) {
        return [{
          field,
          from: displaySettingValue(key, change.from),
          to: displaySettingValue(key, change.to),
          icon: 'mdi-cog-outline'
        }]
      }
      return [{ field, from: null, to: null, icon: 'mdi-cog-outline' }]
    })
  }
  return []
}

function eventDetails(event: JournalEvent): { text: string; icon?: string }[] {
  const { details, subjectId, eventType } = event
  if (eventType === 'MEMBER_ADDED' || eventType === 'MEMBER_REMOVED' || eventType === 'MEMBER_ROLE_CHANGED') {
    const name = typeof details?.name === 'string' && details.name.trim()
      ? details.name
      : subjectId != null ? namesById.value.get(subjectId) : undefined
    if (!name) return []
    if (eventType !== 'MEMBER_ROLE_CHANGED') {
      const role = roleLabel(details?.role)
      return role ? [{ text: name }, { text: t('workspaceJournal.memberRole', { role }) }] : [{ text: name }]
    }
    return [{ text: name }]
  }
  const name = [details?.name, details?.description]
    .find((value): value is string => typeof value === 'string' && value.trim().length > 0)
  if (eventType === 'TIME_ENTRY_CREATED' || eventType === 'TIME_ENTRY_DELETED') {
    const context: { text: string; icon?: string }[] = []
    if (typeof details?.projectName === 'string' && details.projectName.trim()) {
      context.push({ text: details.projectName, icon: 'mdi-folder-outline' })
    }
    if (typeof details?.duration === 'number' && details.duration >= 0) {
      context.push({ text: formatDurationClock(details.duration), icon: 'mdi-clock-outline' })
    }
    if (name) return [{ text: name }, ...context]
    if (context.length) return context
    return [{ text: t('workspaceJournal.entryDetailsUnavailable') }]
  }
  return name ? [{ text: name }] : []
}
const rows = computed(() => events.value.map(event => ({
  event,
  details: eventDetails(event),
  changes: eventChanges(event)
})))
</script>

<template>
  <v-container fluid class="workspace-journal mx-0 py-5 px-4 px-md-7">
    <h1 class="text-h5 font-weight-bold mb-5">{{ t('workspaceJournal.title') }}</h1>
    <v-progress-linear v-if="!workspace.currentWorkspace && !workspace.workspaces.length" indeterminate color="primary" />
    <v-alert v-else-if="!canView" variant="tonal" type="info">{{ t('workspaceJournal.forbidden') }}</v-alert>
    <template v-else>
      <div class="journal-filters mb-4">
        <DateRangePicker v-model="dateRange" :display-value="periodLabel" />
        <v-autocomplete
          v-model="actorId" :items="actorOptions" :aria-label="t('workspaceJournal.author')"
          :placeholder="t('workspaceJournal.allAuthors')" persistent-placeholder
          prepend-inner-icon="mdi-account-outline"
          variant="outlined" density="compact" clearable hide-details
        />
        <v-select
          v-model="groups" :items="groupOptions" :aria-label="t('workspaceJournal.group')"
          :placeholder="t('workspaceJournal.allGroups')" persistent-placeholder
          prepend-inner-icon="mdi-filter-variant"
          variant="outlined" density="compact" multiple hide-details
        >
          <template #selection="{ index }">
            <span v-if="index === 0" class="text-truncate">
              {{ groups.length === 1 ? groupOptions.find(option => option.value === groups[0])?.title
                : t('workspaceJournal.selectedGroups', { count: groups.length }) }}
            </span>
          </template>
        </v-select>
        <v-btn
          v-if="period || actorId != null || groups.length"
          variant="text"
          class="text-none"
          @click="resetFilters"
        >{{ t('workspaceJournal.reset') }}</v-btn>
      </div>

      <v-card variant="flat" border rounded="lg">
        <v-progress-linear v-if="query.isPending.value" indeterminate color="primary" />
        <v-alert v-else-if="query.isError.value && !events.length" variant="tonal" type="error">
          {{ t(getApiErrorStatus(query.error.value) === 400 ? 'workspaceJournal.invalidPeriod' : 'workspaceJournal.loadError') }}
          <template #append>
            <v-btn variant="text" class="text-none" @click="query.refetch()">{{ t('workspaceJournal.retry') }}</v-btn>
          </template>
        </v-alert>
        <v-table v-else hover class="journal-table">
          <colgroup>
            <col />
            <col class="journal-author-col" />
            <col class="journal-date-col" />
          </colgroup>
          <thead>
            <tr>
              <th scope="col">{{ t('workspaceJournal.event') }}</th>
              <th scope="col">{{ t('workspaceJournal.author') }}</th>
              <th scope="col">{{ t('workspaceJournal.dateTime') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="{ event, details, changes } in rows" :key="event.id">
              <td>
                <div class="journal-event">
                  <span class="journal-event-icon" aria-hidden="true">
                    <v-icon :icon="eventIcons[event.eventType]" size="19" />
                  </span>
                  <div class="journal-event-body">
                    <div class="journal-event-title">{{ t('workspaceJournal.events.' + event.eventType) }}</div>
                    <div v-for="(line, index) in details" :key="index" class="journal-event-detail">
                      <v-icon v-if="line.icon" :icon="line.icon" size="15" aria-hidden="true" />
                      <span>{{ line.text }}</span>
                    </div>
                    <dl v-if="changes.length" class="journal-changes">
                      <div v-for="change in changes" :key="change.field" class="journal-change">
                        <dt>
                          <span>{{ change.field }}:</span>
                        </dt>
                        <dd class="journal-change-values">
                          <span v-if="change.from !== null" class="journal-change-old">
                            <del>{{ change.from }}</del>
                          </span>
                          <span v-if="change.to !== null" class="journal-change-new">
                            {{ change.to }}
                          </span>
                        </dd>
                      </div>
                    </dl>
                  </div>
                </div>
              </td>
              <td class="journal-author">{{ event.actorName || (event.actorUserId == null
                ? t('workspaceJournal.system') : t('workspaceJournal.reference', { id: event.actorUserId })) }}</td>
              <td class="journal-date">
                <time :datetime="event.occurredAt">{{ dateTimeFormat.format(new Date(event.occurredAt)) }}</time>
              </td>
            </tr>
            <tr v-if="!events.length">
              <td colspan="3" class="journal-empty text-center">{{ t('workspaceJournal.empty') }}</td>
            </tr>
          </tbody>
        </v-table>
        <div v-if="pageCount > 1" class="journal-pagination d-flex align-center justify-space-between flex-wrap ga-2 px-4 py-2">
          <div class="text-caption text-medium-emphasis" role="status">
            {{ events.length ? t('workspaceJournal.count', { from: firstRow, to: firstRow + events.length - 1, total: pageInfo?.totalElements }) : '' }}
          </div>
          <v-pagination
            v-model="page"
            :length="pageCount"
            :total-visible="5"
            :aria-label="t('workspaceJournal.pagination')"
            density="compact"
          />
        </div>
      </v-card>
    </template>
  </v-container>
</template>

<style scoped>
.workspace-journal {
  max-width: 1200px;
}

.journal-filters {
  display: grid;
  grid-template-columns: minmax(0, 280px) repeat(2, minmax(0, 250px)) auto;
  justify-content: start;
  align-items: center;
  gap: 16px;
}

.journal-filters :deep(.v-field) {
  background-color: var(--ui-kit-surface);
  border-radius: 8px;
  font-size: 0.9rem;
}

.journal-filters :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

.journal-table :deep(table) {
  table-layout: fixed;
}

.journal-author-col {
  width: 23%;
}

.journal-date-col {
  width: 25%;
}

.journal-table :deep(th) {
  --v-table-header-height: 42px;
  color: var(--ui-kit-text-secondary);
  font-size: 0.8125rem;
  font-weight: 600;
}

.journal-table :deep(td) {
  padding-block: 12px;
  overflow-wrap: anywhere;
}

.journal-event {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.journal-event-icon {
  display: grid;
  flex: 0 0 34px;
  height: 34px;
  place-items: center;
  border-radius: 8px;
  background: var(--ui-kit-selection-bg);
  color: var(--ui-kit-primary);
}

.journal-event-title {
  color: var(--ui-kit-text-primary);
  font-size: 0.9375rem;
  font-weight: 600;
}

.journal-event-detail,
.journal-author,
.journal-date,
.journal-empty {
  color: var(--ui-kit-text-secondary);
}

.journal-event-detail {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 2px;
}

.journal-event-body {
  flex: 1;
  min-width: 0;
}

.journal-changes {
  display: grid;
  gap: 4px;
  margin: 6px 0 0;
}

.journal-change {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 3px 4px;
  min-width: 0;
  font-size: 0.84rem;
}

.journal-change dt {
  display: flex;
  align-items: center;
  gap: 5px;
  font-weight: 600;
}

.journal-change-values {
  display: flex;
  flex-wrap: wrap;
  gap: 3px 8px;
  margin: 0;
}

.journal-change-old {
  color: var(--ui-kit-text-secondary);
  opacity: 0.72;
}

.journal-change-new,
.journal-change-old {
  min-width: 0;
  overflow-wrap: anywhere;
}

.journal-date {
  font-variant-numeric: tabular-nums;
}

.journal-pagination {
  border-top: 1px solid var(--ui-kit-border);
}

@media (max-width: 760px) {
  .journal-filters {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 540px) {
  .journal-filters {
    grid-template-columns: 1fr;
  }

  .journal-table :deep(th),
  .journal-table :deep(td) {
    padding-inline: 8px;
  }

  .journal-event-icon {
    display: none;
  }
}
</style>
