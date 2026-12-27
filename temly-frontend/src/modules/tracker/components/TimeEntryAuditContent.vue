<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import BaseButton from '@/common/components/BaseButton.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import { formatDurationClock } from '../utils/history'
import type { TimeEntryAuditChanges, TimeEntryAuditEvent, TimeEntryAuditFieldChange } from '../types'

const props = defineProps<{
  title: string
  startTime: string
  events: TimeEntryAuditEvent[]
  loading?: boolean
  error?: boolean
  denied?: boolean
  projectName: (id: number) => string
  tagName: (id: number) => string
}>()
const emit = defineEmits<{ close: []; retry: []; scrollRoot: [element: HTMLElement] }>()
const scroll = ref<HTMLElement>()
onMounted(() => {
  if (scroll.value) emit('scrollRoot', scroll.value)
})
const { t, locale } = useI18n()
const date = computed(() => new Intl.DateTimeFormat(locale.value, { dateStyle: 'long' }).format(new Date(props.startTime)))
const eventDateFormat = computed(() => new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium', timeStyle: 'short' }))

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

function fieldValue(field: keyof TimeEntryAuditChanges, value: unknown): string {
  if (field === 'duration') return formatDurationClock(typeof value === 'number' ? value : Number(value))
  if (field === 'startTime' || field === 'endTime') return dayjs(String(value)).format('D MMM YYYY, HH:mm')
  if (field === 'projectId') return props.projectName(Number(value))
  if (field === 'tagIds' && Array.isArray(value)) return value.map(id => props.tagName(Number(id))).join(', ')
  return String(value)
}

function fieldChanges(changes: TimeEntryAuditChanges) {
  const entries = Object.entries(changes) as [keyof TimeEntryAuditChanges, TimeEntryAuditFieldChange | null | undefined][]
  return entries.flatMap(([field, change]) => {
    if (!change) return []
    const before = hasValue(change.oldValue) ? fieldValue(field, change.oldValue) : null
    const after = hasValue(change.newValue) ? fieldValue(field, change.newValue) : null
    return before === null && after === null ? [] : [{ field, before, after }]
  })
}

const timeline = computed(() => props.events.map(event => {
  const changes = fieldChanges(event.changes)
  const comparison = changes.some(change => change.before !== null) && changes.some(change => change.after !== null)
  return { event, changes, comparison }
}))
</script>

<template>
  <header class="audit-header">
    <h2>{{ t('tracker.audit.title') }}</h2>
    <v-tooltip :text="t('common.close')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-close" size="small" :aria-label="t('common.close')" @click="emit('close')" /></template></v-tooltip>
  </header>
  <div ref="scroll" class="audit-scroll">
    <div class="audit-entry">
      <div class="audit-entry-title">
        <v-icon icon="mdi-file-document-outline" size="19" />
        <strong>{{ title }}</strong>
      </div>
      <div class="audit-entry-date">
        <v-icon icon="mdi-calendar-outline" size="17" />
        <time :datetime="startTime">{{ date }}</time>
      </div>
    </div>
    <LoadingIndicator v-if="loading" class="audit-status">{{ t('tracker.audit.loading') }}</LoadingIndicator>
    <EmptyState v-else-if="denied" bare icon="mdi-lock-outline" :title="t('tracker.noAccess')" />
    <div v-else-if="error && !events.length" class="audit-error" role="alert">
      <v-icon icon="mdi-alert-circle-outline" />
      <span>{{ t('tracker.audit.loadError') }}</span>
      <BaseButton kind="ghost" size="small" @click="emit('retry')">{{ t('tracker.audit.retry') }}</BaseButton>
    </div>
    <EmptyState v-else-if="!events.length" class="audit-empty-state" bare :title="t('tracker.audit.empty')" :subtitle="t('tracker.audit.emptyHint')" icon="mdi-history" />
    <template v-else>
      <TransitionGroup name="audit-event" tag="ol" class="audit-list">
        <li v-for="{ event, changes, comparison } in timeline" :key="event.id" :class="['audit-event', `audit-event--${event.action.toLowerCase()}`]">
          <span class="audit-marker" aria-hidden="true">
            <v-icon :icon="actionIcons[event.action]" size="16" />
          </span>
          <article class="audit-card">
            <header class="audit-event-header">
              <div class="audit-event-heading">
                <h3>{{ t(`tracker.audit.actions.${event.action.toLowerCase()}`) }}</h3>
                <p><v-icon icon="mdi-account-outline" size="15" />{{ event.actorName }}</p>
              </div>
              <time :datetime="event.changedAt">{{ eventDateFormat.format(new Date(event.changedAt)) }}</time>
            </header>
            <dl :class="['audit-changes', comparison && 'audit-changes--comparison']">
              <div v-if="comparison" class="audit-change-head" aria-hidden="true">
                <span></span><span>{{ t('tracker.audit.before') }}</span><span>{{ t('tracker.audit.after') }}</span>
              </div>
              <div v-for="{ field, before, after } in changes" :key="field" class="audit-change-row">
                <dt><v-icon :icon="fieldIcons[field]" size="16" />{{ t(fieldLabels[field]) }}</dt>
                <template v-if="comparison">
                  <dd class="audit-old-value">
                    <template v-if="before !== null">
                      <del v-if="event.action === 'UPDATED'">{{ before }}</del><span v-else>{{ before }}</span>
                    </template>
                    <span v-else class="audit-missing-value">—</span>
                  </dd>
                  <dd class="audit-new-value">
                    <span v-if="after !== null">{{ after }}</span>
                    <span v-else class="audit-missing-value">—</span>
                  </dd>
                </template>
                <dd v-else class="audit-value">{{ before ?? after }}</dd>
              </div>
            </dl>
          </article>
        </li>
      </TransitionGroup>

      <slot />
    </template>
  </div>
</template>

<style scoped>
.audit-header {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border-bottom: 1px solid var(--border);
}
.audit-header h2 { margin: 0; color: var(--text-primary); font-size: var(--type-section-size); font-weight: 600; }
.audit-scroll { flex: 1 1 auto; min-height: 0; overflow-y: auto; overscroll-behavior: contain; padding: var(--space-4); }
.audit-entry {
  display: grid;
  gap: var(--space-1);
  margin-bottom: var(--space-4);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-menu);
  background: var(--surface-elevated);
}
.audit-entry-title,
.audit-entry-date { display: flex; align-items: flex-start; gap: var(--space-2); min-width: 0; }
.audit-entry-title { font-size: var(--type-control-size); }
.audit-entry-title > .v-icon { flex: 0 0 auto; color: var(--primary); }
.audit-entry-title strong { min-width: 0; overflow-wrap: anywhere; font-weight: 600; }
.audit-entry-date { color: var(--text-secondary); font-size: var(--type-secondary-size); }
.audit-entry-date > .v-icon { flex: 0 0 auto; color: var(--text-secondary); }
.audit-status { min-height: 180px; color: var(--text-secondary); }
.audit-error { display: flex; align-items: center; gap: var(--space-3); padding: var(--space-3); border: 1px solid var(--semantic-warning-border); border-radius: var(--radius-menu); background: color-mix(in srgb, var(--semantic-warning) 10%, var(--surface)); color: var(--text-primary); }
.audit-error .v-icon { color: var(--semantic-warning); }
.audit-list { display: grid; gap: var(--space-3); margin: 0; padding: 0; list-style: none; }
.audit-event {
  position: relative;
  display: grid;
  grid-template-columns: 30px minmax(0, 1fr);
  align-items: start;
  gap: var(--space-2);
}
.audit-event:not(:last-child)::before { position: absolute; top: 36px; height: calc(100% - 36px + var(--space-3)); inset-inline-start: 14px; width: 1px; background: var(--border); content: ''; }
.audit-event--created,
.audit-event--timer_started { --audit-tone: var(--semantic-success); }
.audit-event--updated { --audit-tone: var(--primary); }
.audit-event--deleted { --audit-tone: var(--semantic-danger); }
.audit-event--timer_stopped { --audit-tone: var(--semantic-warning); }
.audit-marker {
  position: relative;
  z-index: 1;
  display: grid;
  width: 30px;
  height: 30px;
  margin-top: var(--space-2);
  place-items: center;
  border: 1px solid color-mix(in srgb, var(--audit-tone) 36%, var(--border));
  border-radius: 50%;
  background: color-mix(in srgb, var(--audit-tone) 12%, var(--surface));
  color: var(--audit-tone);
}
.audit-card { min-width: 0; padding: var(--space-3); border: 1px solid var(--border); border-radius: var(--radius-menu); background: var(--surface-elevated); }
.audit-event-header { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--space-2); }
.audit-event-heading { min-width: 0; }
.audit-event-heading h3 { margin: 0; color: var(--text-primary); font-size: var(--type-control-size); font-weight: 600; line-height: 1.4; }
.audit-event-heading p { display: flex; align-items: center; gap: var(--space-1); margin: var(--space-1) 0 0; color: var(--text-secondary); font-size: var(--type-secondary-size); }
.audit-event-header > time { flex: 0 0 auto; max-width: 45%; color: var(--text-secondary); font-size: var(--type-secondary-size); text-align: right; }
.audit-changes { margin: var(--space-2) 0 0; border-top: 1px solid var(--border); }
.audit-change-head,
.audit-change-row { display: grid; grid-template-columns: minmax(92px, 0.72fr) minmax(0, 1.28fr); align-items: start; gap: var(--space-2); text-align: left; }
.audit-change-head { padding: var(--space-2) 0; color: var(--text-secondary); font-size: var(--type-metadata-size); font-weight: 600; }
.audit-change-row { padding: var(--space-2) 0; border-bottom: 1px solid color-mix(in srgb, var(--border) 72%, transparent); }
.audit-changes--comparison > .audit-change-head,
.audit-changes--comparison > .audit-change-row { grid-template-columns: minmax(92px, 0.72fr) minmax(0, 1fr) minmax(0, 1fr); }
.audit-change-row:last-child { border-bottom: 0; padding-bottom: 0; }
.audit-change-row > dt { display: flex; align-items: flex-start; gap: var(--space-1); min-width: 0; color: var(--text-secondary); font-size: var(--type-secondary-size); overflow-wrap: anywhere; }
.audit-change-row > dt .v-icon { flex: 0 0 auto; color: var(--text-secondary); }
.audit-change-row > dd { display: block; min-width: 0; align-self: start; margin: 0; font-size: var(--type-secondary-size); line-height: 1.45; overflow-wrap: anywhere; word-break: normal; }
.audit-value { color: var(--text-primary); font-weight: 500; }

.audit-new-value { color: var(--text-primary); font-weight: 500; }
.audit-missing-value { color: var(--text-secondary); font-weight: 400; }

.audit-scroll:has(> .audit-empty-state) { display: flex; flex-direction: column; }
.audit-empty-state { flex: 1 1 auto; min-height: 220px; }
.audit-empty-state :deep(.v-icon) { color: var(--primary); }
.audit-event-heading p { overflow-wrap: anywhere; }
.audit-event-enter-active { transition: opacity var(--motion-standard) ease, transform var(--motion-standard) ease; }
.audit-event-enter-from { opacity: 0; transform: translateY(var(--space-2)); }
@media (prefers-reduced-motion: reduce) {
  .audit-event-enter-active { transition: none; }
}
</style>
