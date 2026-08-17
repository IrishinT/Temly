<script setup lang="ts">
import { ref, computed } from 'vue'
import { formatDurationClock } from '@/utils/history'
import type { ProjectResponse, TimeEntryResponse, UpdateTimeEntryRequest } from '@/types/api'
import type { HistoryEntryGroup } from '@/types/history'
import TimeEntryRow from './TimeEntryRow.vue'

const props = withDefaults(
  defineProps<{
    group: HistoryEntryGroup
    projects: ProjectResponse[]
    allEntries?: TimeEntryResponse[]
  }>(),
  {
    allEntries: () => []
  }
)

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: HistoryEntryGroup): void
  (e: 'continue', entry: TimeEntryResponse): void
}>()

// Флаг раскрытия аккордеона
const isExpanded = ref(false)

const isMultiple = computed(() => props.group.items.length > 1)
const count = computed(() => props.group.items.length)
const formattedTotalDuration = computed(() => formatDurationClock(props.group.totalDuration))

const currentProject = computed(() =>
  props.projects.find((p) => p.id === props.group.projectId)
)

function toggleExpand() {
  isExpanded.value = !isExpanded.value
}

// Запустить таймер с параметрами этой группы задач
function handleContinueGroup() {
  if (props.group.items.length > 0) {
    emit('continue', props.group.items[0])
  }
}

// Запрос на удаление всей пачки записей
function handleDeleteGroup() {
  const desc = props.group.description || 'Без описания'
  if (confirm(`Удалить все ${count.value} записи задачи "${desc}"?`)) {
    emit('delete-group', props.group)
  }
}
</script>

<template>
  <div class="group-container">
    <!-- Сценарий 1: Одиночная запись (отображаем сразу обычную строку) -->
    <TimeEntryRow
      v-if="!isMultiple"
      :entry="group.items[0]"
      :projects="projects"
      :allEntries="allEntries"
      @update="emit('update', $event)"
      @delete="emit('delete-entry', $event)"
      @continue="emit('continue', $event)"
    />

    <!-- Сценарий 2: Несколько записей (групповая строка Clockify) -->
    <template v-else>
      <div class="group-header-row" :class="{ 'is-open': isExpanded }">
        <!-- Левая часть: кнопка раскрытия, счетчик, описание -->
        <div class="group-left">
          <button class="btn-toggle-expand" @click="toggleExpand" :title="isExpanded ? 'Свернуть' : 'Развернуть'">
            <v-icon :icon="isExpanded ? 'mdi-chevron-down' : 'mdi-chevron-right'" size="20" />
          </button>

          <span class="count-badge" @click="toggleExpand" title="Количество записей">{{ count }}</span>

          <span
            class="group-title"
            :class="{ 'desc-empty': !group.description }"
            @click="toggleExpand"
          >
            {{ group.description || 'Без описания' }}
          </span>
        </div>

        <!-- Центр: Проект -->
        <div class="group-project">
          <span v-if="currentProject" class="project-badge">
            <span class="project-dot"></span>
            {{ currentProject.name }}
          </span>
        </div>

        <!-- Правая часть: Сумма времени и действия над группой -->
        <div class="group-right">
          <span class="group-total-time">{{ formattedTotalDuration }}</span>

          <div class="group-actions">
            <button
              class="action-btn btn-continue"
              title="Продолжить трекинг этой задачи"
              @click="handleContinueGroup"
            >
              <v-icon icon="mdi-play" size="18" />
            </button>

            <button
              class="action-btn btn-delete"
              title="Удалить всю группу"
              @click="handleDeleteGroup"
            >
              <v-icon icon="mdi-trash-can-outline" size="16" />
            </button>
          </div>
        </div>
      </div>

      <!-- Вложенный детальный список записей -->
      <div v-if="isExpanded" class="group-sub-items" v-auto-animate>
        <TimeEntryRow
          v-for="subEntry in group.items"
          :key="subEntry.id"
          :entry="subEntry"
          :projects="projects"
          :allEntries="allEntries"
          :isSubRow="true"
          @update="emit('update', $event)"
          @delete="emit('delete-entry', $event)"
          @continue="emit('continue', $event)"
        />
      </div>
    </template>
  </div>
</template>

<style scoped>
.group-container {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.group-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.65rem 1rem;
  background: var(--code-bg);
  border: 1px solid var(--border);
  border-radius: 8px;
  gap: 1rem;
  transition: all 0.2s ease;
}

.group-header-row:hover {
  border-color: var(--accent-border);
}

.group-header-row.is-open {
  border-bottom-left-radius: 0;
  border-bottom-right-radius: 0;
  border-bottom-color: transparent;
}

.group-left {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  flex: 1;
  min-width: 0;
}

.btn-toggle-expand {
  background: transparent;
  border: none;
  color: var(--text);
  cursor: pointer;
  padding: 0.2rem;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 4px;
}

.btn-toggle-expand:hover {
  color: var(--text-h);
  background: rgba(255, 255, 255, 0.05);
}

.count-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 22px;
  height: 22px;
  padding: 0 0.35rem;
  background: var(--card-bg);
  border: 1px solid var(--border);
  border-radius: 6px;
  font-size: 0.75rem;
  font-weight: 700;
  color: var(--text);
  cursor: pointer;
}

.group-title {
  color: var(--text-h);
  font-weight: 600;
  font-size: 0.95rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  cursor: pointer;
}

.desc-empty {
  color: var(--text);
  font-style: italic;
}

.group-project {
  flex-shrink: 0;
  min-width: 140px;
}

.project-badge {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  padding: 0.2rem 0.6rem;
  background: var(--accent-bg);
  color: var(--accent);
  border-radius: 6px;
  font-size: 0.8rem;
  font-weight: 600;
}

.project-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent);
}

.group-right {
  display: flex;
  align-items: center;
  gap: 1.25rem;
  flex-shrink: 0;
}

.group-total-time {
  font-family: var(--mono);
  font-weight: 700;
  font-size: 1rem;
  color: var(--text-h);
  min-width: 75px;
  text-align: right;
}

.group-actions {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}

.action-btn {
  background: transparent;
  border: none;
  cursor: pointer;
  padding: 0.35rem;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s, color 0.2s;
}

.btn-continue {
  color: #22c55e;
}

.btn-continue:hover {
  background: rgba(34, 197, 94, 0.15);
}

.btn-delete {
  color: var(--text);
}

.btn-delete:hover {
  color: #ef4444;
  background: rgba(239, 68, 68, 0.15);
}

.group-sub-items {
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
}

@media (max-width: 768px) {
  .group-header-row {
    flex-direction: column;
    align-items: stretch;
    gap: 0.6rem;
  }
  .group-right {
    justify-content: space-between;
    width: 100%;
  }
}
</style>