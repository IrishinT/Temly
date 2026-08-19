<script setup lang="ts">
import { ref, computed, nextTick } from 'vue'
import { formatDurationClock, hasTimeOverlap } from '@/utils/history'
import type { ProjectResponse, TimeEntryResponse, UpdateTimeEntryRequest } from '@/types/api'
import TimeRangeInput from './TimeRangeInput.vue'

const props = withDefaults(
  defineProps<{
    entry: TimeEntryResponse
    projects: ProjectResponse[]
    allEntries?: TimeEntryResponse[]
    isSubRow?: boolean
  }>(),
  {
    allEntries: () => [],
    isSubRow: false
  }
)

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete', entry: TimeEntryResponse): void
  (e: 'continue', entry: TimeEntryResponse): void
}>()

// --- Состояния редактирования ---
type ActiveField = null | 'description' | 'project' | 'time'
const activeField = ref<ActiveField>(null)
const validationError = ref('')

const editDescription = ref('')
const editProjectId = ref<number | null>(null)

const descInputRef = ref<HTMLInputElement | null>(null)

const formattedDuration = computed(() => formatDurationClock(props.entry.duration))
const currentProject = computed(() => props.projects.find((p) => p.id === props.entry.projectId))

function startEditDescription() {
  editDescription.value = props.entry.description || ''
  activeField.value = 'description'
  nextTick(() => descInputRef.value?.focus())
}

function startEditProject() {
  editProjectId.value = props.entry.projectId
  activeField.value = 'project'
}

function cancelEdit() {
  activeField.value = null
  validationError.value = ''
}

function saveDescription() {
  if (activeField.value !== 'description') return
  const trimmed = editDescription.value.trim()
  if (trimmed !== (props.entry.description || '')) {
    emit('update', {
      id: props.entry.id,
      data: {
        description: trimmed || null,
        projectId: props.entry.projectId,
        startTime: props.entry.startTime,
        endTime: props.entry.endTime
      }
    })
  }
  activeField.value = null
}

function onProjectSelected(newProjectId: number | null) {
  if (newProjectId !== props.entry.projectId) {
    emit('update', {
      id: props.entry.id,
      data: {
        description: props.entry.description,
        projectId: newProjectId,
        startTime: props.entry.startTime,
        endTime: props.entry.endTime
      }
    })
  }
  activeField.value = null
}

function onSaveTimeRange(range: { startTime: string; endTime: string }) {
  validationError.value = ''

  // Проверка наложения интервалов
  if (hasTimeOverlap(props.entry.id, range.startTime, range.endTime, props.allEntries)) {
    validationError.value = 'Пересекается с другой записью!'
    return
  }

  emit('update', {
    id: props.entry.id,
    data: {
      description: props.entry.description,
      projectId: props.entry.projectId,
      startTime: range.startTime,
      endTime: range.endTime
    }
  })
  activeField.value = null
}
</script>

<template>
  <v-card
    variant="flat"
    class="entry-row pa-2 px-3 rounded-lg"
    :class="{ 'is-sub-row': isSubRow, 'has-error': !!validationError }"
  >
<!-- 1. Описание задачи (1fr) -->
    <div class="field-desc-wrapper min-w-0">
      <input
        v-if="activeField === 'description'"
        ref="descInputRef"
        v-model="editDescription"
        class="inline-input w-100"
        placeholder="Название задачи..."
        @blur="saveDescription"
        @keydown.enter="saveDescription"
        @keydown.esc="cancelEdit"
      />
      <span
        v-else
        class="desc-text text-truncate d-block cursor-pointer"
        :class="{ 'desc-empty': !entry.description }"
        @click="startEditDescription"
      >
        {{ entry.description || 'Без описания' }}
      </span>
    </div>

    <!-- 2. Проект (220px) -->
    <div class="field-project-wrapper d-flex justify-start min-w-0">
      <div v-if="activeField === 'project'" class="inline-select-box w-100">
        <v-select
          :model-value="editProjectId"
          :items="projects"
          item-title="name"
          item-value="id"
          placeholder="Без проекта"
          density="compact"
          variant="outlined"
          hide-details
          clearable
          autofocus
          class="dark-v-select"
          @update:model-value="onProjectSelected"
          @blur="cancelEdit"
        />
      </div>
      <v-chip
        v-else
        size="small"
        :color="currentProject ? 'var(--accent)' : undefined"
        variant="tonal"
        class="font-weight-medium cursor-pointer text-truncate"
        style="max-width: 100%;"
        prepend-icon="mdi-folder-outline"
        @click="startEditProject"
      >
        {{ currentProject?.name || 'Без проекта' }}
      </v-chip>
    </div>

    <!-- 3. Время (170px) -->
    <div class="field-time-wrapper d-flex justify-end min-w-0">
      <TimeRangeInput
        :start-time="entry.startTime"
        :end-time="entry.endTime"
        @save="onSaveTimeRange"
      />
    </div>

    <!-- 4. Длительность (90px) -->
    <div class="field-duration-wrapper d-flex justify-end min-w-0">
      <span class="duration-text">{{ formattedDuration }}</span>
    </div>

    <!-- 5. Кнопки действий (80px) -->
    <div class="field-actions-wrapper d-flex align-center justify-end ga-1 min-w-0">
      <v-btn icon="mdi-play" size="small" variant="text" color="success" title="Продолжить трекинг" @click="emit('continue', entry)" />
      <v-btn icon="mdi-trash-can-outline" size="small" variant="text" color="error" title="Удалить запись" @click="emit('delete', entry)" />
    </div>

    <!-- Ошибка валидации -->
    <div v-if="validationError" class="row-validation-error">
      {{ validationError }}
    </div>
  </v-card>
</template>

<style scoped>
.entry-row {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 200px 210px 90px 80px;
  align-items: center;
  gap: 1rem;
  background: var(--card-bg) !important;
  border: 1px solid var(--border);
  transition: border-color 0.2s;
}

.entry-row:hover {
  border-color: var(--accent-border);
}

.entry-row.is-sub-row {
  background: var(--bg) !important;
  border-left: 3px solid var(--border);
  border-radius: 0 8px 8px 0;
  margin-left: 1.5rem;
}

.entry-row.has-error {
  border-color: #ef4444 !important;
}

.field-desc-wrapper {
  flex: 1;
  min-width: 0;
}

.desc-text {
  display: block;
  color: var(--text-h);
  font-weight: 500;
  font-size: 0.95rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  cursor: pointer;
  padding: 0.2rem 0.4rem;
  border-radius: 4px;
}

.desc-text:hover {
  background: rgba(255, 255, 255, 0.05);
}

.desc-empty {
  color: var(--text);
  font-style: italic;
}

.field-project-wrapper {
  flex-shrink: 0;
  min-width: 130px;
}

.inline-select-box {
  width: 150px;
}

.dark-v-select :deep(.v-field) {
  font-size: 0.8rem;
  background: var(--bg);
}

.time-range-text {
  font-size: 0.85rem;
  color: var(--text);
  font-family: var(--mono);
  cursor: pointer;
  padding: 0.2rem 0.4rem;
  border-radius: 4px;
}

.time-range-text:hover {
  background: rgba(255, 255, 255, 0.05);
  color: var(--text-h);
}

.duration-text {
  font-family: var(--mono);
  font-weight: 700;
  font-size: 1rem;
  color: var(--text-h);
  min-width: 75px;
  text-align: right;
}

.inline-input {
  width: 100%;
  background: var(--bg);
  border: 1px solid var(--accent);
  border-radius: 4px;
  color: var(--text-h);
  padding: 0.3rem 0.5rem;
  font-size: 0.95rem;
  outline: none;
  box-sizing: border-box;
}

.time-edit-inline {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}

.inline-time-input {
  background: var(--bg);
  border: 1px solid var(--accent);
  border-radius: 4px;
  color: var(--text-h);
  padding: 0.2rem 0.3rem;
  font-family: var(--mono);
  font-size: 0.8rem;
  outline: none;
  width: 55px;
  text-align: center;
}

.row-validation-error {
  position: absolute;
  bottom: -1.3rem;
  right: 1rem;
  font-size: 0.75rem;
  color: #ef4444;
  background: var(--code-bg);
  padding: 0.1rem 0.4rem;
  border-radius: 4px;
  border: 1px solid #ef4444;
  z-index: 5;
}

.cursor-pointer {
  cursor: pointer;
}

.min-w-0 { min-width: 0; }
.w-100 { width: 100%; }

@media (max-width: 768px) {
  .entry-row {
    flex-direction: column;
    align-items: stretch;
  }
  .field-right-wrapper {
    justify-content: space-between;
    width: 100%;
  }
}
</style>