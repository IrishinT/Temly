<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useInfiniteQuery, useQuery } from '@tanstack/vue-query'
import { useIntersectionObserver } from '@vueuse/core'
import dayjs from 'dayjs'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { formatDurationClock } from '@/modules/tracker/utils/history'
import type {
  TimeEntryAuditEvent,
  TimeEntryAuditFieldChange,
  TimeEntryAuditPage,
  TimeEntryAuditChanges,
  TimeEntryResponse
} from '@/modules/tracker/types'
import type { ProjectResponse } from '@/modules/projects/types'
import type { TagResponse } from '@/modules/tags/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const PAGE_SIZE = 10

const props = defineProps<{
  modelValue: boolean
  entry: TimeEntryResponse
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const { t, locale } = useI18n()
const workspaceStore = useWorkspaceStore()
const open = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value)
})
const scrollContainer = ref<HTMLElement | null>(null)
const loadMoreMarker = ref<HTMLElement | null>(null)
const nearEnd = ref(false)

const projectsQuery = useQuery({
  queryKey: computed(() => ['projects', 'all', workspaceStore.activeWorkspaceId]),
  queryFn: async () => (await api.get<ProjectResponse[]>('/projects?includeArchived=true')).data,
  enabled: computed(() => props.modelValue && workspaceStore.canViewTimeEntryAudit),
  staleTime: 60_000
})
const projectsById = computed(() => new Map(projectsQuery.data.value?.map(project => [project.id, project])))

const tagsQuery = useQuery({
  queryKey: computed(() => ['tags', workspaceStore.activeWorkspaceId]),
  queryFn: async () => (await api.get<TagResponse[]>('/tags')).data,
  enabled: computed(() => props.modelValue && workspaceStore.canViewTimeEntryAudit),
  staleTime: 60_000
})
const tagsById = computed(() => new Map([...props.entry.tags, ...(tagsQuery.data.value ?? [])].map(tag => [tag.id, tag])))

const query = useInfiniteQuery({
  queryKey: computed(() => ['time-entry-audit', workspaceStore.activeWorkspaceId, props.entry.id]),
  initialPageParam: 0,
  queryFn: async ({ pageParam }) => {
    const response = await api.get<TimeEntryAuditPage>(`/timer/${props.entry.id}/audit`, {
      params: { page: pageParam, size: PAGE_SIZE }
    })
    return response.data
  },
  getNextPageParam: (lastPage, allPages, requestedPage) => {
    const { number, totalPages } = lastPage.page
    const nextPage = number + 1
    if (number !== requestedPage || nextPage >= totalPages || lastPage.content.length === 0) return undefined
    const previousIds = new Set(allPages.slice(0, -1).flatMap(page => page.content.map(event => event.id)))
    if (lastPage.content.every(event => previousIds.has(event.id))) return undefined
    return nextPage
  },
  enabled: computed(() => props.modelValue && workspaceStore.canViewTimeEntryAudit),
  staleTime: 0
})

const events = computed(() => {
  const uniqueEvents = new Map<number, TimeEntryAuditEvent>()
  query.data.value?.pages.forEach(page => page.content.forEach(event => uniqueEvents.set(event.id, event)))
  return [...uniqueEvents.values()]
})
const entryTitle = computed(() => props.entry.description?.trim() || t('tracker.noDescription'))
const entryDateFormat = computed(() => new Intl.DateTimeFormat(locale.value, { dateStyle: 'long' }))
const eventDateFormat = computed(() => new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium', timeStyle: 'short' }))
const entryDate = computed(() => entryDateFormat.value.format(new Date(props.entry.startTime)))

useIntersectionObserver(loadMoreMarker, ([entry]) => {
  nearEnd.value = entry?.isIntersecting ?? false
}, { root: scrollContainer, rootMargin: '0px 0px 120px' })

watch([open, nearEnd, query.isFetching, query.hasNextPage], ([isOpen, isNearEnd, isFetching, hasNext]) => {
  if (isOpen && workspaceStore.canViewTimeEntryAudit && isNearEnd && !isFetching && hasNext && !query.isFetchNextPageError.value) {
    nearEnd.value = false
    void query.fetchNextPage({ cancelRefetch: false })
  }
}, { flush: 'post' })

const fieldLabels: Record<keyof TimeEntryAuditChanges, string> = {
  description: 'tracker.audit.fields.description',
  projectId: 'tracker.audit.fields.project',
  startTime: 'tracker.audit.fields.startTime',
  endTime: 'tracker.audit.fields.endTime',
  duration: 'tracker.audit.fields.duration',
  tagIds: 'tracker.audit.fields.tags'
}

const fieldIcons: Record<keyof TimeEntryAuditChanges, string> = {
  description: 'mdi-text-box-outline',
  projectId: 'mdi-folder-outline',
  startTime: 'mdi-play-circle-outline',
  endTime: 'mdi-stop-circle-outline',
  duration: 'mdi-clock-outline',
  tagIds: 'mdi-tag-outline'
}

const actionIcons: Record<TimeEntryAuditEvent['action'], string> = {
  CREATED: 'mdi-file-document-outline',
  UPDATED: 'mdi-pencil-outline',
  DELETED: 'mdi-delete-outline',
  TIMER_STARTED: 'mdi-play',
  TIMER_STOPPED: 'mdi-stop'
}

function hasValue(value: unknown): boolean {
  if (typeof value === 'string') return value.trim().length > 0
  if (Array.isArray(value)) return value.length > 0
  return value != null
}

function fieldChanges(eventChanges: TimeEntryAuditChanges) {
  const changes = Object.entries(eventChanges) as [keyof TimeEntryAuditChanges, TimeEntryAuditFieldChange | null | undefined][]
  return changes.flatMap(([field, change]) => {
    if (!change) return []
    const before = hasValue(change.oldValue) ? fieldValue(field, change.oldValue) : null
    const after = hasValue(change.newValue) ? fieldValue(field, change.newValue) : null
    if (before === null && after === null) return []

    return [{ field, before, after }]
  })
}

function fieldValue(field: keyof TimeEntryAuditChanges, value: unknown): string {
  if (field === 'duration') return formatDurationClock(typeof value === 'number' ? value : Number(value))
  if (field === 'startTime' || field === 'endTime') return dayjs(String(value)).format('D MMM YYYY, HH:mm')
  if (field === 'projectId') {
    const id = Number(value)
    const project = projectsById.value.get(id)
    const currentEntry = id === props.entry.projectId ? props.entry : null
    const clientName = project ? project.clientName : currentEntry?.clientName
    const projectName = project?.name ?? currentEntry?.projectName ?? `#${String(value)}`
    return clientName ? `${clientName} / ${projectName}` : projectName
  }
  if (field === 'tagIds' && Array.isArray(value)) {
    return value.map(id => tagsById.value.get(Number(id))?.name ?? `#${String(id)}`).join(', ')
  }
  return String(value)
}
</script>

<template>
  <v-navigation-drawer
    v-model="open"
    location="right"
    temporary
    width="560"
    class="audit-drawer"
  >
    <div class="audit-layout">
      <header class="audit-header">
        <h2>{{ t('tracker.audit.title') }}</h2>
        <v-btn
          icon="mdi-close"
          variant="text"
          size="small"
          :aria-label="t('common.close')"
          @click="open = false"
        />
      </header>

      <div ref="scrollContainer" class="audit-scroll">
        <div class="audit-entry">
          <div class="entry-description">
            <v-icon icon="mdi-file-document-outline" size="19" />
            <strong>{{ entryTitle }}</strong>
          </div>
          <div class="entry-date">
            <v-icon icon="mdi-calendar-outline" size="19" />
            <time :datetime="entry.startTime">{{ entryDate }}</time>
          </div>
        </div>

        <div v-if="query.isLoading.value" class="audit-status" role="status">
          <v-progress-circular indeterminate size="24" />
          <span>{{ t('tracker.audit.loading') }}</span>
        </div>
        <v-alert v-else-if="query.isError.value && events.length === 0" type="warning" variant="tonal">
          {{ t('tracker.audit.loadError') }}
        </v-alert>
        <p v-else-if="events.length === 0" class="audit-status">
          {{ t('tracker.audit.empty') }}
        </p>

        <template v-else>
          <TransitionGroup name="audit-event" tag="div" class="audit-list">
            <div v-for="event in events" :key="event.id" class="audit-event">
              <span class="event-marker" aria-hidden="true">
                <v-icon :icon="actionIcons[event.action]" size="16" />
              </span>
              <article class="event-card">
                <header class="event-header">
                  <div class="event-heading">
                    <h3>{{ t(`tracker.audit.actions.${event.action.toLowerCase()}`) }}</h3>
                    <p class="event-author">
                      <span role="img" :aria-label="t('tracker.audit.author')" :title="t('tracker.audit.author')">
                        <v-icon icon="mdi-account-outline" size="15" aria-hidden="true" />
                      </span>
                      {{ event.actorName }}
                    </p>
                  </div>
                  <time :datetime="event.changedAt" class="event-date">
                    {{ eventDateFormat.format(new Date(event.changedAt)) }}
                  </time>
                </header>

                <dl class="field-changes">
                  <div v-for="{ field, before, after } in fieldChanges(event.changes)" :key="field" class="field-card">
                    <dt>
                      <v-icon :icon="fieldIcons[field]" size="17" />
                      <span>{{ t(fieldLabels[field]) }}:</span>
                    </dt>
                    <dd class="field-values" :class="{ 'field-values--single': before === null || after === null }">
                      <span v-if="before !== null" class="old-value">
                        <del v-if="event.action === 'UPDATED'">{{ before }}</del>
                        <span v-else>{{ before }}</span>
                      </span>
                      <span v-if="after !== null" class="new-value">{{ after }}</span>
                    </dd>
                  </div>
                </dl>
              </article>
            </div>
          </TransitionGroup>

          <v-alert v-if="query.isFetchNextPageError.value" type="warning" variant="tonal" class="mt-4">
            {{ t('tracker.audit.loadMoreError') }}
            <template #append>
              <v-btn variant="text" size="small" @click="query.fetchNextPage()">
                {{ t('tracker.audit.retry') }}
              </v-btn>
            </template>
          </v-alert>
          <div
            v-if="query.hasNextPage.value"
            :key="query.data.value?.pages.length"
            ref="loadMoreMarker"
            class="audit-load-marker"
            role="status"
          >
            <template v-if="query.isFetchingNextPage.value">
              <v-progress-circular indeterminate size="20" />
              <span>{{ t('tracker.audit.loadingMore') }}</span>
            </template>
          </div>
        </template>
      </div>
    </div>
  </v-navigation-drawer>
</template>

<style scoped>
.audit-drawer {
  --audit-muted: rgba(var(--v-theme-on-surface), 0.7);
  max-width: 100vw;
  background: var(--ui-kit-surface);
  border-left: 1px solid var(--ui-kit-border);
}

.audit-layout {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.audit-header {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 16px;
}

.audit-header h2 {
  margin: 0;
  font-size: 1.125rem;
  font-weight: 700;
  line-height: 1.25;
}

.audit-scroll {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 4px 16px 16px;
}

.audit-entry,
.event-card {
  background: color-mix(in srgb, var(--ui-kit-surface) 97%, var(--ui-kit-text-primary) 3%);
  border: 1px solid var(--ui-kit-border);
  border-radius: 10px;
}

.audit-entry {
  display: grid;
  gap: 3px;
  margin-bottom: 16px;
  padding: 10px 12px;
}

.entry-description {
  font-size: 0.9rem;
}

.entry-description,
.entry-date,
.field-card dt {
  display: flex;
  align-items: center;
  gap: 8px;
}

.entry-description strong,
.event-heading,
.field-values > span {
  min-width: 0;
  overflow-wrap: anywhere;
}

.entry-date,
.event-heading p,
.event-date,
.old-value {
  color: var(--audit-muted);
}

.entry-date,
.event-heading p,
.event-date,
.field-card dt {
  font-size: 0.8rem;
}

.audit-list {
  --timeline-gap: 14px;
  --marker-size: 26px;
  --marker-offset: 10px;
  display: grid;
  gap: var(--timeline-gap);
}

.audit-event {
  position: relative;
  display: grid;
  grid-template-columns: var(--marker-size) minmax(0, 1fr);
  gap: 9px;
  align-items: start;
}

.audit-event:not(:last-child)::before {
  position: absolute;
  inset-block: var(--marker-offset) calc(-1 * (var(--timeline-gap) + var(--marker-offset)));
  inset-inline-start: calc(var(--marker-size) / 2);
  width: 1px;
  background: var(--ui-kit-border);
  content: '';
}

.event-marker {
  position: relative;
  display: grid;
  place-items: center;
  width: var(--marker-size);
  height: var(--marker-size);
  margin-top: var(--marker-offset);
  color: var(--ui-kit-primary);
  background: color-mix(in srgb, var(--ui-kit-surface) 92%, var(--ui-kit-primary) 8%);
  border: 1px solid color-mix(in srgb, var(--ui-kit-border), var(--ui-kit-primary) 32%);
  border-radius: 50%;
}

.event-card {
  min-width: 0;
  padding: 11px 12px;
}

.event-header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 3px 8px;
  margin: 0;
}

.event-header:has(+ .field-changes > .field-card) {
  margin-bottom: 8px;
}

.event-heading {
  flex: 1 1 auto;
}

.event-heading h3 {
  font-size: 0.875rem;
  font-weight: 700;
}

.event-heading h3,
.event-heading p {
  margin: 0;
  line-height: 1.35;
}

.event-heading .event-author {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 3px;
}

.event-author > span {
  display: inline-flex;
  flex: none;
}

.event-date {
  flex: 0 1 auto;
  max-width: 46%;
  text-align: right;
  line-height: 1.35;
  font-variant-numeric: tabular-nums;
}

.field-changes {
  display: grid;
  gap: 5px;
  margin: 0;
}

.field-card {
  display: grid;
  grid-template-columns: minmax(0, 7.75rem) minmax(0, 1fr);
  align-items: baseline;
  gap: 10px;
  padding: 6px 9px;
  background: var(--ui-kit-surface);
  border-radius: 5px;
}

.field-card dt {
  gap: 5px;
  color: var(--audit-muted);
  font-weight: 600;
  line-height: 1.4;
}

.field-card dt :deep(.v-icon) {
  flex: none;
}

.field-card dt > span {
  min-width: 0;
  overflow-wrap: anywhere;
}

.field-values {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  min-width: 0;
  align-items: baseline;
  column-gap: 12px;
  margin: 0;
  font-size: 0.84rem;
  line-height: 1.4;
}

.old-value {
  grid-area: 1 / 1;
}

.new-value {
  grid-area: 1 / 2;
  font-weight: 600;
}

.field-values--single > span {
  grid-column: 1 / -1;
}

.audit-status,
.audit-load-marker {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--audit-muted);
  font-size: 0.82rem;
}

.audit-status { min-height: 100px; }
.audit-load-marker { min-height: 40px; margin-top: 6px; }

.audit-event-enter-active { transition: opacity 180ms ease, transform 180ms ease; }
.audit-event-enter-from { opacity: 0; transform: translateY(5px); }

@media (max-width: 600px) {
  .audit-header { padding-inline: 14px; }
  .audit-scroll { padding-inline: 14px; }
  .event-header { flex-wrap: wrap; }
  .event-date { max-width: 100%; }
}

@media (max-width: 420px) {
  .field-card {
    grid-template-columns: minmax(0, 6.5rem) minmax(0, 1fr);
    gap: 6px;
  }

  .field-values { column-gap: 8px; }
}

@media (prefers-reduced-motion: reduce) {
  .audit-event-enter-active { transition: none; }
}
</style>
