<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import BaseButton from '@/common/components/BaseButton.vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import TimeEntryAuditContent from '@/modules/tracker/components/TimeEntryAuditContent.vue'
import type { TimeEntryAuditEvent } from '@/modules/tracker/types'

type AuditState = 'timeline' | 'loading' | 'error' | 'empty' | 'pagination'


const { t } = useI18n()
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

const visibleEvents = computed(() => state.value === 'pagination' ? demoEvents.slice(0, paginationCount.value) : demoEvents)
const hasMoreEvents = computed(() => state.value === 'pagination' && paginationCount.value < demoEvents.length)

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
      <BaseButton
        v-for="item in auditStates"
        :key="item.value"
        size="small"
        kind="ghost"
        :class="state === item.value && 'ui-kit-audit-demo-state-active'"
        @click="setState(item.value)"
      >
        {{ item.label }}
      </BaseButton>
    </div>

    <BaseButton v-if="!panelOpen" kind="outlined" @click="panelOpen = true">Открыть панель истории</BaseButton>
    <aside v-else class="ui-kit-audit-drawer" aria-label="История изменений записи">
      <TimeEntryAuditContent
        title="Подготовка и согласование макетов личного кабинета"
        :start-time="entryDate.toISOString()"
        :events="state === 'empty' || state === 'error' ? [] : visibleEvents"
        :loading="state === 'loading'"
        :error="state === 'error'"
        :project-name="id => projectNames[id] ?? `#${id}`"
        :tag-name="id => tagNames[id] ?? `#${id}`"
        @close="panelOpen = false"
        @retry="state = 'timeline'"
      >
          <div v-if="state === 'pagination' && (hasMoreEvents || paginationLoading)" class="ui-kit-audit-pagination">
            <LoadingIndicator v-if="paginationLoading" class="ui-kit-audit-pagination-loading">{{ t('tracker.audit.loadingMore') }}</LoadingIndicator>
            <BaseButton v-else kind="outlined" size="small" @click="showMore">Загрузить ещё</BaseButton>
          </div>
      </TimeEntryAuditContent>
    </aside>
  </section>
</template>
