<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import dayjs from 'dayjs'
import { useI18n } from 'vue-i18n'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import { formatDurationClock } from '@/modules/tracker/utils/history'
import type { TimeEntryAuditChanges, TimeEntryAuditEvent, TimeEntryAuditFieldChange } from '@/modules/tracker/types'

type AuditState = 'timeline' | 'loading' | 'error' | 'empty' | 'pagination'
type AuditField = keyof TimeEntryAuditChanges

const { t, locale } = useI18n()
const state = ref<AuditState>('timeline')
const paginationCount = ref(2)
const paginationLoading = ref(false)
const panelOpen = ref(true)
let paginationTimer: ReturnType<typeof setTimeout> | undefined
const auditStates: { value: AuditState; label: string }[] = [
  { value: 'timeline', label: 'События' },
  { value: 'loading', label: 'Загрузка' },
  { value: 'error', label: 'Ошибка' },
  { value: 'empty', label: 'Пусто' },
  { value: 'pagination', label: 'Пагинация' }
]
const entryDate = dayjs()
const projectNames: Record<number, string> = {
  1: 'Гранд-Строй / Лендинг ЖК «Северный парк»',
  2: 'Внутренние задачи / Подготовка годового отчёта'
}
const tagNames: Record<number, string> = { 1: 'дизайн', 2: 'обсуждение', 3: 'разработка', 4: 'аналитика' }
const fieldLabels: Record<AuditField, string> = {
  description: 'tracker.audit.fields.description',
  projectId: 'tracker.audit.fields.project',
  startTime: 'tracker.audit.fields.startTime',
  endTime: 'tracker.audit.fields.endTime',
  duration: 'tracker.audit.fields.duration',
  tagIds: 'tracker.audit.fields.tags'
}
const fieldIcons: Record<AuditField, string> = {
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
const demoEvents: TimeEntryAuditEvent[] = [
  {
    id: 5, timeEntryId: 1, actorUserId: 1, actorName: 'Алексей Смирнов', action: 'TIMER_STOPPED',
    changedAt: entryDate.subtract(18, 'minute').toISOString(),
    changes: {
      endTime: { oldValue: null, newValue: entryDate.subtract(18, 'minute').toISOString() },
      duration: { oldValue: 1860, newValue: 2460 }
    }
  },
  {
    id: 4, timeEntryId: 1, actorUserId: 2, actorName: 'Мария Кузнецова', action: 'UPDATED',
    changedAt: entryDate.subtract(31, 'minute').toISOString(),
    changes: {
      description: {
        oldValue: 'Сверка макетов с заказчиком',
        newValue: 'Сверка макетов с заказчиком: согласование мобильной версии и правки навигации по разделам личного кабинета'
      },
      projectId: { oldValue: 1, newValue: 2 },
      duration: { oldValue: 1860, newValue: 2460 },
      tagIds: { oldValue: [1, 2], newValue: [1, 3, 4] }
    }
  },
  {
    id: 3, timeEntryId: 1, actorUserId: 1, actorName: 'Алексей Смирнов', action: 'TIMER_STARTED',
    changedAt: entryDate.subtract(72, 'minute').toISOString(),
    changes: {
      description: { oldValue: null, newValue: 'Сверка макетов с заказчиком' },
      projectId: { oldValue: null, newValue: 1 },
      startTime: { oldValue: null, newValue: entryDate.subtract(72, 'minute').toISOString() },
      tagIds: { oldValue: null, newValue: [1, 2] }
    }
  },
  {
    id: 2, timeEntryId: 1, actorUserId: 3, actorName: 'Ирина Волкова', action: 'CREATED',
    changedAt: entryDate.subtract(1, 'day').toISOString(),
    changes: {
      description: { oldValue: null, newValue: 'Подготовка структуры презентации для клиента' },
      projectId: { oldValue: null, newValue: 2 },
      startTime: { oldValue: null, newValue: entryDate.subtract(1, 'day').hour(14).toISOString() },
      endTime: { oldValue: null, newValue: entryDate.subtract(1, 'day').hour(15).toISOString() },
      duration: { oldValue: null, newValue: 3600 }
    }
  },
  {
    id: 1, timeEntryId: 1, actorUserId: 1, actorName: 'Алексей Смирнов', action: 'DELETED',
    changedAt: entryDate.subtract(2, 'day').toISOString(),
    changes: {
      description: { oldValue: 'Проверка ссылок в итоговом отчёте', newValue: null },
      projectId: { oldValue: 1, newValue: null },
      duration: { oldValue: 900, newValue: null },
      tagIds: { oldValue: [4], newValue: null }
    }
  }
]

const eventDateFormat = computed(() => new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium', timeStyle: 'short' }))
const visibleEvents = computed(() => state.value === 'pagination' ? demoEvents.slice(0, paginationCount.value) : demoEvents)
const hasMoreEvents = computed(() => state.value === 'pagination' && paginationCount.value < demoEvents.length)

function hasValue(value: unknown): boolean {
  if (typeof value === 'string') return value.trim().length > 0
  if (Array.isArray(value)) return value.length > 0
  return value != null
}

function fieldValue(field: AuditField, value: unknown): string {
  if (field === 'duration') return formatDurationClock(typeof value === 'number' ? value : Number(value))
  if (field === 'startTime' || field === 'endTime') return dayjs(String(value)).format('D MMM YYYY, HH:mm')
  if (field === 'projectId') return projectNames[Number(value)] ?? `#${String(value)}`
  if (field === 'tagIds' && Array.isArray(value)) return value.map(id => tagNames[Number(id)] ?? `#${String(id)}`).join(', ')
  return String(value)
}

function fieldChanges(changes: TimeEntryAuditChanges) {
  const entries = Object.entries(changes) as [AuditField, TimeEntryAuditFieldChange | null | undefined][]
  return entries.flatMap(([field, change]) => {
    if (!change) return []
    const before = hasValue(change.oldValue) ? fieldValue(field, change.oldValue) : null
    const after = hasValue(change.newValue) ? fieldValue(field, change.newValue) : null
    return before === null && after === null ? [] : [{ field, before, after }]
  })
}

function hasOldValue(event: TimeEntryAuditEvent) {
  return fieldChanges(event.changes).some(change => change.before !== null)
}

function hasNewValue(event: TimeEntryAuditEvent) {
  return fieldChanges(event.changes).some(change => change.after !== null)
}

function hasComparison(event: TimeEntryAuditEvent) {
  return hasOldValue(event) && hasNewValue(event)
}

function showMore() {
  paginationLoading.value = true
  paginationTimer = setTimeout(() => {
    paginationCount.value = Math.min(paginationCount.value + 2, demoEvents.length)
    paginationLoading.value = false
    paginationTimer = undefined
  }, 450)
}

function setState(value: AuditState) {
  if (paginationTimer) clearTimeout(paginationTimer)
  paginationTimer = undefined
  paginationLoading.value = false
  state.value = value
  paginationCount.value = 2
}

onBeforeUnmount(() => {
  if (paginationTimer) clearTimeout(paginationTimer)
})
</script>

<template>
  <section class="ui-kit-audit-demo">
    <div class="ui-kit-audit-demo-controls" aria-label="Состояния истории изменений">
      <UiKitButton
        v-for="item in auditStates"
        :key="item.value"
        size="small"
        kind="ghost"
        :class="state === item.value && 'ui-kit-audit-demo-state-active'"
        @click="setState(item.value)"
      >
        {{ item.label }}
      </UiKitButton>
    </div>

    <UiKitButton v-if="!panelOpen" kind="outlined" @click="panelOpen = true">Открыть панель истории</UiKitButton>
    <aside v-else class="ui-kit-audit-drawer" aria-label="История изменений записи">
      <header class="ui-kit-audit-header">
        <div>
          <h2>{{ t('tracker.audit.title') }}</h2>
        </div>
        <UiKitButton kind="ghost" compact icon="mdi-close" size="small" aria-label="Закрыть панель" @click="panelOpen = false" />
      </header>

      <div class="ui-kit-audit-scroll">
        <div class="ui-kit-audit-entry">
          <div class="ui-kit-audit-entry-title">
            <v-icon icon="mdi-file-document-outline" size="19" />
            <strong>Подготовка и согласование макетов личного кабинета</strong>
          </div>
          <div class="ui-kit-audit-entry-date">
            <v-icon icon="mdi-calendar-outline" size="17" />
            <time>{{ entryDate.format('D MMMM YYYY') }}</time>
          </div>
        </div>

        <LoadingIndicator v-if="state === 'loading'" class="ui-kit-audit-status">{{ t('tracker.audit.loading') }}</LoadingIndicator>
        <v-alert v-else-if="state === 'error'" class="ui-kit-audit-error" variant="tonal" role="alert">
          <template #prepend><v-icon icon="mdi-alert-circle-outline" /></template>
          <span>{{ t('tracker.audit.loadError') }}</span>
          <template #append>
            <UiKitButton kind="ghost" size="small" @click="state = 'timeline'">{{ t('tracker.audit.retry') }}</UiKitButton>
          </template>
        </v-alert>
        <EmptyState
          v-else-if="state === 'empty'"
          class="ui-kit-empty-state ui-kit-audit-empty-state"
          :title="t('tracker.audit.empty')"
          subtitle="Изменения записи появятся здесь."
          icon="mdi-history"
        />
        <template v-else>
          <TransitionGroup name="audit-event" tag="ol" class="ui-kit-audit-list">
            <li v-for="event in visibleEvents" :key="event.id" :class="['ui-kit-audit-event', `ui-kit-audit-event--${event.action.toLowerCase()}`]">
              <span class="ui-kit-audit-marker" aria-hidden="true">
                <v-icon :icon="actionIcons[event.action]" size="16" />
              </span>
              <article class="ui-kit-audit-card">
                <header class="ui-kit-audit-event-header">
                  <div class="ui-kit-audit-event-heading">
                    <h3>{{ t(`tracker.audit.actions.${event.action.toLowerCase()}`) }}</h3>
                    <p><v-icon icon="mdi-account-outline" size="15" />{{ event.actorName }}</p>
                  </div>
                  <time>{{ eventDateFormat.format(new Date(event.changedAt)) }}</time>
                </header>
                <dl :class="['ui-kit-audit-changes', hasComparison(event) && 'ui-kit-audit-changes--comparison']">
                  <div v-if="hasComparison(event)" class="ui-kit-audit-change-head" aria-hidden="true">
                    <span></span><span>Было</span><span>Стало</span>
                  </div>
                  <div v-for="{ field, before, after } in fieldChanges(event.changes)" :key="field" class="ui-kit-audit-change-row">
                    <dt><v-icon :icon="fieldIcons[field]" size="16" />{{ t(fieldLabels[field]) }}</dt>
                    <template v-if="hasComparison(event)">
                      <dd class="ui-kit-audit-old-value">
                        <template v-if="before !== null">
                          <del v-if="event.action === 'UPDATED'">{{ before }}</del><span v-else>{{ before }}</span>
                        </template>
                        <span v-else class="ui-kit-audit-missing-value">—</span>
                      </dd>
                      <dd class="ui-kit-audit-new-value">
                        <span v-if="after !== null">{{ after }}</span>
                        <span v-else class="ui-kit-audit-missing-value">—</span>
                      </dd>
                    </template>
                    <dd v-else class="ui-kit-audit-value">{{ before ?? after }}</dd>
                  </div>
                </dl>
              </article>
            </li>
          </TransitionGroup>

          <div v-if="state === 'pagination' && (hasMoreEvents || paginationLoading)" class="ui-kit-audit-pagination">
            <LoadingIndicator v-if="paginationLoading" class="ui-kit-audit-pagination-loading">{{ t('tracker.audit.loadingMore') }}</LoadingIndicator>
            <UiKitButton v-else kind="outlined" size="small" @click="showMore">Загрузить ещё</UiKitButton>
          </div>
        </template>
      </div>
    </aside>
  </section>
</template>
