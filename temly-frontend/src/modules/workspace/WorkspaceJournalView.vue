<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import dayjs from 'dayjs'
import { api } from '@/common/api/client'
import { getApiErrorStatus } from '@/common/api/errors'
import DateRangePicker from '@/common/components/DateRangePicker.vue'
import FormControls from '@/common/components/FormControls.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import WorkspaceJournalEventRow from './components/WorkspaceJournalEventRow.vue'
import WorkspaceJournalPanel from './components/WorkspaceJournalPanel.vue'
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

const eventPresentation: Record<EventType, { icon: string; tone: EventGroup }> = {
  TIME_ENTRY_CREATED: { icon: 'mdi-timer-outline', tone: 'timeEntries' },
  TIME_ENTRY_DELETED: { icon: 'mdi-timer-outline', tone: 'timeEntries' },
  PROJECT_CREATED: { icon: 'mdi-folder-outline', tone: 'projects' },
  PROJECT_DELETED: { icon: 'mdi-folder-outline', tone: 'projects' },
  CLIENT_CREATED: { icon: 'mdi-domain', tone: 'clients' },
  CLIENT_DELETED: { icon: 'mdi-domain', tone: 'clients' },
  MEMBER_ADDED: { icon: 'mdi-account-outline', tone: 'members' },
  MEMBER_REMOVED: { icon: 'mdi-account-outline', tone: 'members' },
  MEMBER_ROLE_CHANGED: { icon: 'mdi-account-outline', tone: 'members' },
  WORKSPACE_SETTINGS_CHANGED: { icon: 'mdi-cog-outline', tone: 'settings' }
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
const invalidPeriodError = computed(() => getApiErrorStatus(query.error.value) === 400)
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

function eventDetails(event: JournalEvent): { text: string; icon?: string; label?: string }[] {
  const { details, subjectId, eventType } = event
  if (eventType === 'MEMBER_ADDED' || eventType === 'MEMBER_REMOVED' || eventType === 'MEMBER_ROLE_CHANGED') {
    const name = typeof details?.name === 'string' && details.name.trim()
      ? details.name
      : subjectId != null ? namesById.value.get(subjectId) : undefined
    if (!name) return []
    if (eventType !== 'MEMBER_ROLE_CHANGED') {
      const role = roleLabel(details?.role)
      return role ? [{ text: name }, { text: t('workspaceJournal.memberRole', { role }), icon: 'mdi-account-outline', label: t('workspaceJournal.role') }] : [{ text: name }]
    }
    return [{ text: name }]
  }
  const name = [details?.name, details?.description]
    .find((value): value is string => typeof value === 'string' && value.trim().length > 0)
  if (eventType === 'TIME_ENTRY_CREATED' || eventType === 'TIME_ENTRY_DELETED') {
    const context: { text: string; icon?: string; label?: string }[] = []
    if (typeof details?.projectName === 'string' && details.projectName.trim()) {
      context.push({ text: details.projectName, icon: 'mdi-folder-outline', label: t('workspaceJournal.project') })
    }
    if (typeof details?.duration === 'number' && details.duration >= 0) {
      context.push({ text: formatDurationClock(details.duration), icon: 'mdi-clock-outline', label: t('workspaceJournal.duration') })
    }
    if (name) return [{ text: name }, ...context]
    if (context.length) return context
    return [{ text: t('workspaceJournal.entryDetailsUnavailable') }]
  }
  return name ? [{ text: name }] : []
}

function displayDateTime(value: string) {
  const date = new Date(value)
  const now = new Date()
  const dayNumber = (item: Date) => Date.UTC(item.getFullYear(), item.getMonth(), item.getDate())
  const dayDifference = Math.round((dayNumber(now) - dayNumber(date)) / 86_400_000)
  const time = new Intl.DateTimeFormat(locale.value, { hour: '2-digit', minute: '2-digit' }).format(date)
  if (dayDifference === 0) return `${t('tracker.today')}, ${time}`
  if (dayDifference === 1) return `${t('tracker.yesterday')}, ${time}`
  const calendarDate = new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium' }).format(date)
  return `${calendarDate}, ${time}`
}

const rows = computed(() => events.value.map(event => ({
  event,
  details: eventDetails(event),
  changes: eventChanges(event),
  displayedDate: displayDateTime(event.occurredAt)
})))
const journalState = computed<'content' | 'loading' | 'empty' | 'error' | 'forbidden'>(() => {
  if (!workspace.currentWorkspace && !workspace.workspaces.length) return 'loading'
  if (!canView.value) return 'forbidden'
  if (query.isPending.value) return 'loading'
  if (query.isError.value && !events.value.length) return 'error'
  if (!events.value.length) return 'empty'
  return 'content'
})
</script>

<template>
  <div class="workspace-journal py-5">
    <WorkspaceJournalPanel
      :title="t('workspaceJournal.panelTitle')"
      :description="t('workspaceJournal.description')"
      :state="journalState"
      :event-heading="t('workspaceJournal.event')"
      :author-heading="t('workspaceJournal.author')"
      :date-heading="t('workspaceJournal.dateTime')"
    >
      <template #filters>
      <FormControls fill="light" typography="control" menu-typography="menu">
        <DateRangePicker v-model="dateRange" :display-value="periodLabel" field-variant="light" />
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
      </FormControls>
      </template>
      <template #filterActions>
        <v-tooltip :text="t('workspaceJournal.reset')" content-class="edited-tooltip">
        <template #activator="{ props }"><BaseButton
          v-bind="props"
          kind="ghost"
          compact
          icon="mdi-filter-remove-outline"
          :aria-label="t('workspaceJournal.reset')"
          :disabled="!(period || actorId != null || groups.length) || query.isFetching.value"
          @click="resetFilters"
        /></template>
        </v-tooltip>
      </template>
      <template #loading><LoadingIndicator>{{ t('common.loading') }}</LoadingIndicator></template>
      <template #empty><EmptyState size="section" bare icon="mdi-history" :title="t('workspaceJournal.empty')" min-height="var(--journal-state-min-height)" /></template>
      <template #error>
        <EmptyState
          size="section"
          bare
          icon="mdi-alert-circle-outline"
          :title="t('workspaceJournal.loadError')"
          :subtitle="t(invalidPeriodError ? 'workspaceJournal.invalidPeriod' : 'workspaceJournal.loadErrorDetails')"
          min-height="var(--journal-state-min-height)"
        >
          <template #actions>
            <BaseButton v-if="!invalidPeriodError" kind="outlined" prepend-icon="mdi-refresh" @click="query.refetch()">{{ t('workspaceJournal.retry') }}</BaseButton>
          </template>
        </EmptyState>
      </template>
      <template #forbidden><EmptyState size="section" bare icon="mdi-lock-outline" :title="t('workspaceJournal.accessDeniedTitle')" :subtitle="t('workspaceJournal.forbidden')" min-height="var(--journal-state-min-height)" /></template>
      <template #rows>
        <WorkspaceJournalEventRow
          v-for="{ event, details, changes, displayedDate } in rows"
          :key="event.id"
          :event-tone="eventPresentation[event.eventType].tone"
          :event-icon="eventPresentation[event.eventType].icon"
          :title="t('workspaceJournal.events.' + event.eventType)"
          :details="details"
          :changes="changes"
          :actor="event.actorName || (event.actorUserId == null ? t('workspaceJournal.system') : t('workspaceJournal.reference', { id: event.actorUserId }))"
          :displayed-date="displayedDate"
          :datetime="event.occurredAt"
        />
      </template>
      <template #pagination>
        <v-pagination
          v-if="pageCount > 1"
          v-model="page"
          :length="pageCount"
          :total-visible="5"
          :aria-label="t('workspaceJournal.pagination')"
          density="compact"
          class="workspace-journal-pagination-control"
        />
      </template>
      <template #page-status>
        <span role="status">{{ events.length ? t('workspaceJournal.count', { from: (pageInfo?.number ?? 0) * (pageInfo?.size ?? PAGE_SIZE) + 1, to: (pageInfo?.number ?? 0) * (pageInfo?.size ?? PAGE_SIZE) + events.length, total: pageInfo?.totalElements }) : '' }}</span>
      </template>
    </WorkspaceJournalPanel>
  </div>
</template>

<style scoped>
.workspace-journal { max-width: 1200px; }
</style>
