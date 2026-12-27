<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import DateRangePicker from '@/common/components/DateRangePicker.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import FormControls from '@/common/components/FormControls.vue'
import WorkspaceJournalEventRow from '@/modules/workspace/components/WorkspaceJournalEventRow.vue'
import WorkspaceJournalPanel from '@/modules/workspace/components/WorkspaceJournalPanel.vue'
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
const panelState = computed(() => state.value === 'content' && filteredEvents.value.length === 0 ? 'empty' : state.value)

function showState(value: typeof state.value) {
  state.value = value
  page.value = 1
}
</script>

<template>
  <WorkspaceJournalPanel
    :title="t('workspaceJournal.panelTitle')"
    :description="t('workspaceJournal.description')"
    :state="panelState"
    :event-heading="t('workspaceJournal.event')"
    :author-heading="t('workspaceJournal.author')"
    :date-heading="t('workspaceJournal.dateTime')"
  >
    <template #header-actions>
      <v-btn-toggle :model-value="state" mandatory divided density="compact" class="flex-wrap h-auto" @update:model-value="showState">
        <v-btn value="content" class="text-none">Записи</v-btn>
        <v-btn value="loading" class="text-none">Загрузка</v-btn>
        <v-btn value="empty" class="text-none">Пусто</v-btn>
        <v-btn value="error" class="text-none">Ошибка</v-btn>
        <v-btn value="forbidden" class="text-none">Нет доступа</v-btn>
      </v-btn-toggle>
    </template>
    <template #filters>
      <FormControls fill="light" typography="control" menu-typography="menu">
        <DateRangePicker v-model="dateRange" :display-value="periodLabel" field-variant="light" />
        <v-select v-model="actor" :items="workspaceJournalActors" item-title="title" item-value="value" aria-label="Автор" prepend-inner-icon="mdi-account-outline" hide-details />
        <v-select v-model="group" :items="workspaceJournalGroups" item-title="title" item-value="value" aria-label="Группа событий" prepend-inner-icon="mdi-filter-variant" hide-details />
      </FormControls>
    </template>
    <template #loading><LoadingIndicator>Загружаем журнал…</LoadingIndicator></template>
    <template #empty>
      <EmptyState size="section" bare :title="state === 'empty' ? 'Событий за этот период нет' : 'По этим фильтрам событий нет'" subtitle="Измените период или фильтры журнала." :icon="state === 'empty' ? 'mdi-history' : 'mdi-filter-off-outline'" min-height="var(--journal-state-min-height)" />
    </template>
    <template #error>
      <EmptyState size="section" bare title="Не удалось загрузить журнал" subtitle="Проверьте подключение и повторите попытку." icon="mdi-alert-circle-outline" min-height="var(--journal-state-min-height)">
        <template #actions><BaseButton kind="outlined" prepend-icon="mdi-refresh" @click="showState('content')">Повторить</BaseButton></template>
      </EmptyState>
    </template>
    <template #forbidden>
      <EmptyState size="section" bare title="Нет доступа" subtitle="Для просмотра журнала нужна роль владельца или администратора пространства." icon="mdi-lock-outline" min-height="var(--journal-state-min-height)" />
    </template>
    <template #rows>
      <WorkspaceJournalEventRow
        v-for="event in filteredEvents"
        :key="event.id"
        :event-tone="event.group"
        :event-icon="event.icon"
        :title="workspaceJournalEventTitles[event.eventType]"
        :details="event.details.map(detail => ({ text: detail.text, icon: detail.icon, label: detail.label }))"
        :changes="event.changes ?? []"
        :actor="event.actor"
        :displayed-date="page === 1 ? event.date : '12 дек. 2026, 09:14'"
      />
    </template>
    <template #pagination>
      <v-pagination v-model="page" :length="2" :total-visible="3" density="compact" class="workspace-journal-pagination-control" />
    </template>
  </WorkspaceJournalPanel>
</template>
