<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import DateRangePicker from '@/common/components/DateRangePicker.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import WorkspaceJournalEventRow from './components/WorkspaceJournalEventRow.vue'
import type { JournalGroup } from './workspaceUiKitTypes'
import { workspaceJournalActors, workspaceJournalDemoEvents, workspaceJournalEventTitles, workspaceJournalGroups } from './workspaceUiKitDemoData'

const state = ref<'content' | 'loading' | 'empty' | 'error' | 'forbidden'>('content')
const actor = ref<number | null>(null)
const group = ref<JournalGroup | null>(null)
const page = ref(1)
const dateRange = ref<[Date, Date] | null>(null)
const { t } = useI18n()
const periodLabel = computed(() => dateRange.value
  ? new Intl.DateTimeFormat('ru-RU', { dateStyle: 'short' }).formatRange(...dateRange.value)
  : t('workspaceJournal.defaultPeriod'))
const filteredEvents = computed(() => workspaceJournalDemoEvents.filter(event => (!actor.value || event.actorId === actor.value) && (!group.value || event.group === group.value)))

function showState(value: typeof state.value) {
  state.value = value
  page.value = 1
}
</script>

<template>
  <div class="d-flex flex-column ga-4 ui-kit-report-examples ui-kit-journal-demo">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <div class="d-flex flex-wrap justify-space-between align-center ga-3 mb-4">
        <div>
          <h2 class="text-h6 font-weight-bold">Журнал пространства</h2>
          <p class="text-body-2 text-medium-emphasis mb-0">События, авторы, объекты и изменения в пространстве.</p>
        </div>
        <v-btn-toggle :model-value="state" mandatory divided density="compact" class="flex-wrap h-auto" @update:model-value="showState">
          <v-btn value="content" class="text-none">Записи</v-btn>
          <v-btn value="loading" class="text-none">Загрузка</v-btn>
          <v-btn value="empty" class="text-none">Пусто</v-btn>
          <v-btn value="error" class="text-none">Ошибка</v-btn>
          <v-btn value="forbidden" class="text-none">Нет доступа</v-btn>
        </v-btn-toggle>
      </div>

      <UiKitFormControls v-if="state !== 'forbidden'" fill="light" typography="control" menu-typography="menu">
        <div class="journal-demo-filters">
          <DateRangePicker v-model="dateRange" :display-value="periodLabel" ui-kit-demo />
          <v-select v-model="actor" :items="workspaceJournalActors" item-title="title" item-value="value" aria-label="Автор" prepend-inner-icon="mdi-account-outline" hide-details />
          <v-select v-model="group" :items="workspaceJournalGroups" item-title="title" item-value="value" aria-label="Группа событий" prepend-inner-icon="mdi-filter-variant" hide-details />
        </div>
      </UiKitFormControls>

      <div v-if="state === 'error'" class="journal-demo-state">
        <EmptyState class="ui-kit-empty-state journal-demo-error-state" bare title="Не удалось загрузить журнал" subtitle="Проверьте подключение и повторите попытку." icon="mdi-alert-circle-outline" min-height="var(--ui-kit-journal-state-min-height)" />
        <UiKitButton kind="outlined" prepend-icon="mdi-refresh" @click="showState('content')">Повторить</UiKitButton>
      </div>
      <div v-else-if="state === 'forbidden'" class="journal-demo-state">
        <EmptyState class="ui-kit-empty-state" bare title="Нет доступа" subtitle="Для просмотра журнала нужна роль владельца или администратора пространства." icon="mdi-lock-outline" min-height="var(--ui-kit-journal-state-min-height)" />
      </div>
      <div v-else-if="state === 'empty' || (state === 'content' && filteredEvents.length === 0)" class="journal-demo-state">
        <EmptyState class="ui-kit-empty-state" bare :title="state === 'empty' ? 'Событий за этот период нет' : 'По этим фильтрам событий нет'" subtitle="Измените период или фильтры журнала." :icon="state === 'empty' ? 'mdi-history' : 'mdi-filter-off-outline'" min-height="var(--ui-kit-journal-state-min-height)" />
      </div>
      <div v-else-if="state === 'loading'" class="journal-demo-state"><LoadingIndicator>Загружаем журнал…</LoadingIndicator></div>
      <v-table v-else class="journal-demo-table ui-type-table">
        <thead><tr><th>Событие</th><th>Автор</th><th>Дата и время</th></tr></thead>
        <tbody>
          <WorkspaceJournalEventRow
            v-for="event in filteredEvents"
            :key="event.id"
            :event="event"
            :title="workspaceJournalEventTitles[event.eventType]"
            :displayed-date="page === 1 ? event.date : '12 дек. 2026, 09:14'"
          />
        </tbody>
      </v-table>
      <div v-if="state === 'content' && filteredEvents.length" class="d-flex justify-center mt-3">
        <v-pagination v-model="page" :length="2" :total-visible="3" density="compact" class="ui-kit-report-pagination" />
      </div>
    </v-card>
  </div>
</template>
