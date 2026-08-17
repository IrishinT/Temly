<script setup lang="ts">
import { ref, computed, nextTick } from 'vue'
import dayjs from 'dayjs'
import { formatDurationClock, formatTimeRange, hasTimeOverlap } from '@/utils/history'
import type { ProjectResponse, TimeEntryResponse, UpdateTimeEntryRequest } from '@/types/api'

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

// --- Состояние inline-редактирования ---
type ActiveField = null | 'description' | 'project' | 'time'
const activeField = ref<ActiveField>(null)
const validationError = ref('')

// Локальные буферы для редактирования
const editDescription = ref('')
const editProjectId = ref<number | null>(null)
const editStartTime = ref('') // "HH:mm"
const editEndTime = ref('')   // "HH:mm"

const descInputRef = ref<HTMLInputElement | null>(null)
const startTimeInputRef = ref<HTMLInputElement | null>(null)

// --- Вычисляемые свойства ---
const formattedDuration = computed(() => formatDurationClock(props.entry.duration))
const formattedTimeRange = computed(() => formatTimeRange(props.entry.startTime, props.entry.endTime))

const currentProject = computed(() =>
  props.projects.find((p) => p.id === props.entry.projectId)
)

// --- Переключение режимов ---
function startEditDescription() {
  editDescription.value = props.entry.description || ''
  activeField.value = 'description'
  nextTick(() => descInputRef.value?.focus())
}

function startEditProject() {
  editProjectId.value = props.entry.projectId
  activeField.value = 'project'
}

function startEditTime() {
  validationError.value = ''
  editStartTime.value = dayjs(props.entry.startTime).format('HH:mm')
  editEndTime.value = props.entry.endTime ? dayjs(props.entry.endTime).format('HH:mm') : ''
  activeField.value = 'time'
  nextTick(() => startTimeInputRef.value?.focus())
}

function cancelEdit() {
  activeField.value = null
  validationError.value = ''
}

// --- Сохранение изменений ---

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

function saveTimeRange() {
  if (activeField.value !== 'time') return
  validationError.value = ''

  if (!editStartTime.value || !editEndTime.value) {
    validationError.value = 'Укажите время начала и окончания'
    return
  }

  // Базовая дата дня старта
  const baseDate = dayjs(props.entry.startTime).format('YYYY-MM-DD')
  const [startH, startM] = editStartTime.value.split(':').map(Number)
  const [endH, endM] = editEndTime.value.split(':').map(Number)

  let newStart = dayjs(baseDate).hour(startH).minute(startM).second(0)
  let newEnd = dayjs(baseDate).hour(endH).minute(endM).second(0)

  // Обработка перехода через полночь (например: 23:00 -> 01:30)
  if (newEnd.isBefore(newStart) || newEnd.isSame(newStart)) {
    newEnd = newEnd.add(1, 'day')
  }

  const newStartIso = newStart.toISOString()
  const newEndIso = newEnd.toISOString()

  // Валидация наложений
  if (hasTimeOverlap(props.entry.id, newStartIso, newEndIso, props.allEntries)) {
    validationError.value = 'Интервал пересекается с другой записью!'
    return
  }

  emit('update', {
    id: props.entry.id,
    data: {
      description: props.entry.description,
      projectId: props.entry.projectId,
      startTime: newStartIso,
      endTime: newEndIso
    }
  })
  activeField.value = null
}
</script>

<template>
  <div
    class="entry-row"
    :class="{
      'is-sub-row': isSubRow,
      'has-error': !!validationError
    }"
  >
    <!-- 1. Левая часть: Описание задачи -->
    <div class="field-desc-wrapper">
      <!-- Inline-инпут описания -->
      <input
        v-if="activeField === 'description'"
        ref="descInputRef"
        v-model="editDescription"
        class="inline-input desc-input"
        placeholder="Название задачи..."
        @blur="saveDescription"
        @keydown.enter="saveDescription"
        @keydown.esc="cancelEdit"
      />

      <!-- Текст описания -->
      <span
        v-else
        class="desc-text"
        :class="{ 'desc-empty': !entry.description }"
        title="Нажмите для редактирования"
        @click="startEditDescription"
      >
        {{ entry.description || 'Без описания' }}
      </span>
    </div>

    <!-- 2. Проект -->
    <div class="field-project-wrapper">
      <!-- Селект проекта на месте -->
      <div v-if="activeField === 'project'" class="inline-select-container">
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
          class="project-v-select"
          @update:model-value="onProjectSelected"
          @blur="cancelEdit"
        />
      </div>

      <!-- Бейдж проекта -->
      <span
        v-else
        class="project-badge"
        :class="{ 'no-project': !currentProject }"
        title="Нажмите для смены проекта"
        @click="startEditProject"
      >
        <span class="project-dot" :class="{ active: !!currentProject }"></span>
        {{ currentProject?.name || '+ Проект' }}
      </span>
    </div>

    <!-- 3. Правая часть: Интервал времени, длительность, действия -->
    <div class="field-right-wrapper">
      <!-- Редактирование интервала времени -->
      <div v-if="activeField === 'time'" class="time-edit-inline">
        <input
          ref="startTimeInputRef"
          v-model="editStartTime"
          type="time"
          class="inline-time-input"
          @keydown.enter="saveTimeRange"
          @keydown.esc="cancelEdit"
        />
        <span class="time-sep">–</span>
        <input
          v-model="editEndTime"
          type="time"
          class="inline-time-input"
          @keydown.enter="saveTimeRange"
          @keydown.esc="cancelEdit"
        />
        <button class="btn-time-confirm" title="Сохранить" @click="saveTimeRange">✓</button>
        <button class="btn-time-cancel" title="Отмена" @click="cancelEdit">✕</button>
      </div>

      <!-- Отображение интервала времени -->
      <span
        v-else
        class="time-range-text"
        title="Нажмите для изменения времени"
        @click="startEditTime"
      >
        {{ formattedTimeRange }}
      </span>

      <!-- Длительность -->
      <span class="duration-text">{{ formattedDuration }}</span>

      <!-- Действия: Play и Delete -->
      <div class="row-actions">
        <button
          class="action-btn btn-continue"
          title="Продолжить трекинг"
          @click="emit('continue', entry)"
        >
          <v-icon icon="mdi-play" size="18" />
        </button>

        <button
          class="action-btn btn-delete"
          title="Удалить запись"
          @click="emit('delete', entry)"
        >
          <v-icon icon="mdi-trash-can-outline" size="16" />
        </button>
      </div>
    </div>

    <!-- Всплывающая ошибка валидации -->
    <div v-if="validationError" class="row-validation-error">
      {{ validationError }}
    </div>
  </div>
</template>

<style scoped>
.entry-row {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.65rem 1rem;
  background: var(--card-bg);
  border: 1px solid var(--border);
  border-radius: 8px;
  gap: 1rem;
  transition: all 0.2s ease;
}

.entry-row:hover {
  border-color: var(--accent-border);
}

.entry-row.is-sub-row {
  background: var(--bg);
  border-color: var(--border);
  border-left: 3px solid var(--border);
  border-radius: 0 6px 6px 0;
  margin-left: 1.5rem;
  padding: 0.5rem 0.85rem;
}

.entry-row.has-error {
  border-color: #ef4444 !important;
}

/* Описание */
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
  padding: 0.25rem 0.4rem;
  border-radius: 4px;
}

.desc-text:hover {
  background: rgba(255, 255, 255, 0.05);
}

.desc-empty {
  color: var(--text);
  font-style: italic;
}

/* Проект */
.field-project-wrapper {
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
  cursor: pointer;
  transition: background 0.2s;
}

.project-badge:hover {
  filter: brightness(1.2);
}

.project-badge.no-project {
  background: rgba(255, 255, 255, 0.05);
  color: var(--text);
  font-weight: 400;
}

.project-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--text);
}

.project-dot.active {
  background: var(--accent);
}

.inline-select-container {
  width: 160px;
}

.project-v-select :deep(.v-field) {
  font-size: 0.8rem;
  background: var(--bg);
}

/* Правая секция */
.field-right-wrapper {
  display: flex;
  align-items: center;
  gap: 1rem;
  flex-shrink: 0;
}

.time-range-text {
  font-size: 0.85rem;
  color: var(--text);
  font-family: var(--mono);
  cursor: pointer;
  padding: 0.25rem 0.4rem;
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

/* Кнопки действий */
.row-actions {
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

/* Общие стили inline-инпутов */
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
  gap: 0.3rem;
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
  width: 70px;
}

.time-sep {
  color: var(--text);
}

.btn-time-confirm,
.btn-time-cancel {
  background: transparent;
  border: none;
  cursor: pointer;
  font-size: 0.85rem;
  padding: 0.2rem 0.3rem;
  border-radius: 4px;
}

.btn-time-confirm {
  color: #22c55e;
}

.btn-time-cancel {
  color: #ef4444;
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

@media (max-width: 768px) {
  .entry-row {
    flex-direction: column;
    align-items: stretch;
    gap: 0.6rem;
  }
  .field-right-wrapper {
    justify-content: space-between;
    width: 100%;
  }
}
</style>