<script setup lang="ts">
import { computed, ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import EmptyState from '@/common/components/EmptyState.vue'

const state = ref<'content' | 'loading' | 'empty' | 'error' | 'forbidden'>('content')
const actor = ref<number | null>(null)
const group = ref<string | null>(null)
const page = ref(1)
const events = [
  { icon: 'mdi-account-cog-outline', kind: 'Роль участника изменена', subject: 'Анна Орлова', actor: 'Алексей Смирнов', actorId: 1, group: 'members', date: 'Сегодня, 14:32', detail: 'Участник → Менеджер' },
  { icon: 'mdi-folder-outline', kind: 'Проект создан', subject: 'Лендинг ЖК «Северный парк»', actor: 'Анна Орлова', actorId: 2, group: 'projects', date: 'Сегодня, 11:08', detail: 'Клиент: Гранд-Строй' },
  { icon: 'mdi-timer-outline', kind: 'Запись времени удалена', subject: 'Подготовка макетов', actor: 'Алексей Смирнов', actorId: 1, group: 'time', date: 'Вчера, 18:47', detail: 'Продолжительность: 00:42:18' }
]
const filteredEvents = computed(() => events.filter(event => (!actor.value || event.actorId === actor.value) && (!group.value || event.group === group.value)))

function showState(value: typeof state.value) {
  state.value = value
  page.value = 1
}
</script>

<template>
  <div class="d-flex flex-column ga-4">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <div class="d-flex flex-wrap justify-space-between align-center ga-3 mb-4">
        <div>
          <h2 class="text-h6 font-weight-bold">Журнал пространства</h2>
          <p class="text-body-2 text-medium-emphasis mb-0">Фильтры событий, автор и постраничная таблица аудита.</p>
        </div>
        <v-btn-toggle :model-value="state" mandatory divided density="compact" class="flex-wrap h-auto" @update:model-value="showState">
          <v-btn value="content" class="text-none">Записи</v-btn>
          <v-btn value="loading" class="text-none">Загрузка</v-btn>
          <v-btn value="empty" class="text-none">Пусто</v-btn>
          <v-btn value="error" class="text-none">Ошибка</v-btn>
          <v-btn value="forbidden" class="text-none">Нет доступа</v-btn>
        </v-btn-toggle>
      </div>

      <div class="ui-kit-fill-demo">
        <v-row align="center" class="mb-1">
          <v-col cols="12" sm="4"><v-text-field class="ui-kit-report-field" label="Период" model-value="15.12.2026 — 21.12.2026" prepend-inner-icon="mdi-calendar-range" variant="outlined" density="compact" readonly hide-details /></v-col>
          <v-col cols="12" sm="4"><v-select v-model="actor" class="ui-kit-report-field" label="Участник" :items="[{ title: 'Все участники', value: null }, { title: 'Алексей Смирнов', value: 1 }, { title: 'Анна Орлова', value: 2 }]" variant="outlined" density="compact" hide-details /></v-col>
          <v-col cols="12" sm="4"><v-select v-model="group" class="ui-kit-report-field" label="Тип события" :items="[{ title: 'Все события', value: null }, { title: 'Записи времени', value: 'time' }, { title: 'Проекты и клиенты', value: 'projects' }, { title: 'Участники', value: 'members' }]" variant="outlined" density="compact" hide-details /></v-col>
        </v-row>
      </div>

      <v-alert v-if="state === 'error'" type="warning" variant="tonal" class="mb-3">
        Не удалось загрузить журнал. <UiKitButton kind="ghost" size="small" @click="showState('content')">Повторить</UiKitButton>
      </v-alert>
      <v-alert v-else-if="state === 'forbidden'" type="info" variant="tonal" class="mb-3">Для просмотра журнала нужна роль владельца или администратора.</v-alert>

      <v-skeleton-loader v-if="state === 'loading'" type="table-row@4" class="bg-surface" />
      <EmptyState v-else-if="state === 'empty'" title="Событий за этот период нет" subtitle="Измените период или фильтры журнала." icon="mdi-history" />
      <EmptyState v-else-if="state === 'content' && filteredEvents.length === 0" title="По этим фильтрам событий нет" subtitle="Измените фильтры журнала." icon="mdi-filter-off-outline" />
      <v-table v-else-if="state === 'content' || state === 'error'" class="border rounded-lg">
        <thead><tr><th>Событие</th><th>Объект и изменение</th><th>Автор</th><th>Дата</th></tr></thead>
        <tbody>
          <tr v-for="event in filteredEvents" :key="event.kind">
            <td><v-icon :icon="event.icon" color="primary" size="18" class="me-2" />{{ event.kind }}</td>
            <td><strong>{{ event.subject }}</strong><div class="text-caption text-medium-emphasis">{{ event.detail }}</div></td>
            <td>{{ event.actor }}</td>
            <td class="text-no-wrap">{{ page === 1 ? event.date : '12 дек. 2026, 09:14' }}</td>
          </tr>
        </tbody>
      </v-table>
      <div v-if="state === 'content'" class="d-flex flex-wrap justify-space-between align-center ga-2 mt-3">
        <span class="text-caption text-medium-emphasis">1–25 из 38 событий</span>
        <v-pagination v-model="page" :length="2" :total-visible="3" density="compact" />
      </div>
    </v-card>
  </div>
</template>
