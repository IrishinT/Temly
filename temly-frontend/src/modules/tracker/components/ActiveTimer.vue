<script setup lang="ts">
import { getApiErrorCode, getApiErrorMessage } from '@/common/api/errors'
import { ref, watch, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useTimerStore } from '@/modules/tracker/stores/timer.ts'
import { useNotificationStore } from '@/common/stores/notification'
import { useQueryClient } from '@tanstack/vue-query'
import { refreshAfterApiError } from '@/common/api/apiErrors'
import { useDebounceFn } from '@vueuse/core'
import ClientProjectSelector from '@/modules/projects/components/ClientProjectSelector.vue'
import TagSelector from '@/modules/tags/components/TagSelector.vue'
import DescriptionInput from './DescriptionInput.vue'
import ManualTimer from './ManualTimer.vue'
import type { CreateTimeEntryRequest, TimeEntryResponse, SuggestedTask } from '@/modules/tracker/types'
import type { ProjectResponse } from '@/modules/projects/types'
import type { CreateTagRequest, TagResponse } from '@/modules/tags/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

const props = defineProps<{
  allEntries?: TimeEntryResponse[]
  timer?: Pick<ReturnType<typeof useTimerStore>, 'activeEntry' | 'isRunning' | 'elapsedSeconds' | 'start' | 'stop' | 'updateActive'>
  projects?: ProjectResponse[]
  tags?: TagResponse[]
  maxTags?: number
  createTag?: (tag: CreateTagRequest) => TagResponse
  createEntry?: (entry: CreateTimeEntryRequest) => void
  uiKitDemo?: boolean
}>()

const emit = defineEmits<{
  (e: 'timer-stopped'): void
  (e: 'timer-started'): void
  (e: 'entry-created'): void
}>()

const timer = props.timer ?? useTimerStore()
const notify = useNotificationStore()
const queryClient = useQueryClient()

const mode = ref<'timer' | 'manual'>('timer')
const description = ref('')
const selectedProjectId = ref<number | null>(null)
const selectedTagIds = ref<number[]>([])

let initializedEntryId: number | null = null

watch(
  () => timer.activeEntry,
  (active) => {
    if (!active) {
      initializedEntryId = null
      description.value = ''
      selectedProjectId.value = null
      selectedTagIds.value = []
      return
    }

    if (active.id !== 0 && active.id !== initializedEntryId) {
      initializedEntryId = active.id
      description.value = active.description || ''
      selectedProjectId.value = active.projectId
      selectedTagIds.value = active.tags ? active.tags.map(tag => tag.id) : []
      mode.value = 'timer'
    }
  },
  { immediate: true }
)

const autoSaveDescription = useDebounceFn(() => {
  if (timer.isRunning) timer.updateActive({ description: description.value })
}, 500)

function onDescriptionInput() {
  if (timer.isRunning) autoSaveDescription()
}

function onProjectChange() {
  if (timer.isRunning) {
    timer.updateActive({ projectId: selectedProjectId.value })
  }
}

function onTagsChange() {
  if (timer.isRunning) {
    timer.updateActive({ tagIds: selectedTagIds.value })
  }
}

async function onTaskSelected(task: SuggestedTask) {
  selectedProjectId.value = task.projectId
  selectedTagIds.value = task.tagIds

  if (document.activeElement instanceof HTMLElement) {
    document.activeElement.blur()
  }

  if (!timer.isRunning) {
    try {
      await timer.start({
        description: task.rawDescription,
        projectId: task.projectId,
        tagIds: task.tagIds
      })
      emit('timer-started')
    } catch (err: unknown) {
      notify.error(getApiErrorMessage(err) || t('tracker.entrySaveError'))
      refreshAfterApiError(queryClient, err)
    }
  } else {
    timer.updateActive({
      description: task.rawDescription,
      projectId: task.projectId,
      tagIds: task.tagIds
    })
  }
}

const formattedTime = computed(() => {
  const total = timer.elapsedSeconds
  const hours = Math.floor(total / 3600).toString().padStart(2, '0')
  const minutes = Math.floor((total % 3600) / 60).toString().padStart(2, '0')
  const seconds = (total % 60).toString().padStart(2, '0')
  return `${hours}:${minutes}:${seconds}`
})

async function toggleTimer() {
  if (timer.isRunning) {
    timer.updateActive({
      description: description.value.trim() || null,
      projectId: selectedProjectId.value,
      tagIds: selectedTagIds.value
    })

    try {
      await timer.stop()
      emit('timer-stopped')
    } catch (err: unknown) {
      if (getApiErrorCode(err) === 'TIMER_NO_ACTIVE') {
        // Уже остановлен на сервере: обновим историю
        emit('timer-stopped')
        return
      }
      notify.error(getApiErrorMessage(err) || t('tracker.stopError'))
      refreshAfterApiError(queryClient, err)
    }
  } else {
    try {
      await timer.start({
        description: description.value.trim() || undefined,
        projectId: selectedProjectId.value,
        tagIds: selectedTagIds.value
      })
      emit('timer-started')
    } catch (err: unknown) {
      notify.error(getApiErrorMessage(err) || t('tracker.entrySaveError'))
      refreshAfterApiError(queryClient, err)
    }
  }
}
</script>

<template>
  <v-card class="pa-4 rounded-xl timer-card" elevation="4">
    <div class="d-flex align-center ga-3">
      <div class="flex-grow-1 min-w-0">
        <!-- Режим ручного ввода -->
        <ManualTimer
          v-if="mode === 'manual'"
          v-model:description="description"
          v-model:project-id="selectedProjectId"
          v-model:tag-ids="selectedTagIds"
          :all-entries="allEntries"
          :projects="props.projects"
          :tags="props.tags"
          :max-tags="props.maxTags"
          :create-tag="props.createTag"
          :create-entry="props.createEntry"
          :ui-kit-demo="props.uiKitDemo"
          @created="emit('entry-created')"
        />

        <!-- Режим живого таймера -->
        <v-row v-else align="center">
          <!-- Описание -->
          <v-col cols="12" class="py-1">
            <DescriptionInput
              v-model="description"
              density="comfortable"
              :placeholder="t('tracker.workingOn')"
              :class="props.uiKitDemo ? 'ui-kit-report-field' : undefined"
              @change="onDescriptionInput"
              @task-selected="onTaskSelected"
            />
          </v-col>

          <!-- Проект -->
          <v-col cols="12" sm="7" md="5" lg="4" class="py-1">
            <ClientProjectSelector
              v-model="selectedProjectId"
              :projects="props.projects"
              density="comfortable"
              @change="onProjectChange"
            />
          </v-col>

          <!-- Теги -->
          <v-col cols="12" sm="5" md="4" lg="3" class="py-1">
            <TagSelector
              v-model="selectedTagIds"
              :tags="props.tags"
              :max-tags="props.maxTags"
              :create-tag="props.createTag"
              density="comfortable"
              limit-entry-tags
              :allow-create="props.tags === undefined ? workspaceStore.canManageEntities : !!props.createTag"
              @update:model-value="onTagsChange"
            />
          </v-col>

          <v-spacer class="d-none d-md-block" />

          <!-- Время и Кнопка Старт/Стоп -->
          <v-col cols="12" md="auto" class="py-1 d-flex align-center justify-space-between justify-md-end actions-wrapper">
            <div class="time-display" :class="{ 'time-running': timer.isRunning }">
              {{ formattedTime }}
            </div>

            <v-btn
              :color="timer.isRunning ? '#ef4444' : '#22c55e'"
              :prepend-icon="timer.isRunning ? 'mdi-stop' : 'mdi-play'"
              size="large"
              elevation="2"
              :class="[
                'font-weight-bold btn-toggle',
                props.uiKitDemo && (timer.isRunning
                  ? 'ui-kit-semantic-action ui-kit-semantic-filled ui-kit-semantic-filled-balanced ui-kit-semantic-warning'
                  : 'ui-kit-semantic-action ui-kit-semantic-filled ui-kit-semantic-filled-balanced ui-kit-semantic-success')
              ]"
              @click="toggleTimer"
            >
              {{ timer.isRunning ? t('tracker.stop') : t('tracker.start') }}
            </v-btn>
          </v-col>
        </v-row>
      </div>

      <!-- Кнопки переключения режимов -->
      <div class="mode-switchers d-flex flex-column justify-center ga-2">
        <v-btn
          icon="mdi-timer-outline"
          size="small"
          :variant="props.uiKitDemo ? 'outlined' : mode === 'timer' ? 'flat' : 'text'"
          :color="props.uiKitDemo ? undefined : mode === 'timer' ? 'primary' : 'default'"
          :class="props.uiKitDemo ? ['ui-kit-outlined-action', 'ui-kit-compact-action', mode === 'timer' && 'ui-kit-mode-active'] : undefined"
          :title="t('tracker.timerMode')"
          :disabled="timer.isRunning"
          @click="mode = 'timer'"
        />
        <v-btn
          icon="mdi-clock-outline"
          size="small"
          :variant="props.uiKitDemo ? 'outlined' : mode === 'manual' ? 'flat' : 'text'"
          :color="props.uiKitDemo ? undefined : mode === 'manual' ? 'primary' : 'default'"
          :class="props.uiKitDemo ? ['ui-kit-outlined-action', 'ui-kit-compact-action', mode === 'manual' && 'ui-kit-mode-active'] : undefined"
          :title="t('tracker.manualMode')"
          :disabled="timer.isRunning"
          @click="mode = 'manual'"
        />
      </div>
    </div>
  </v-card>
</template>

<style scoped>
.timer-card {
  background: var(--ui-kit-surface) !important;
  border: 1px solid var(--ui-kit-border) !important;
  color: var(--ui-kit-text-primary) !important;
}

.actions-wrapper {
  gap: 1.25rem;
  flex-shrink: 0;
}

.time-display {
  font-family: var(--v-font-body);
  font-size: 1.75rem;
  font-weight: 700;
  color: var(--ui-kit-text-primary);
  letter-spacing: 0.06em;
  white-space: nowrap;
  transition: color 0.2s ease;
}

.time-running {
  color: var(--ui-kit-primary) !important;
}

.btn-toggle {
  color: white !important;
  border-radius: 10px;
  width: 135px;
  min-width: 135px;
  flex-shrink: 0;
  text-transform: none;
  font-size: 1rem;
}

.mode-switchers {
  border-left: 1px solid var(--ui-kit-border);
  padding-left: 0.75rem;
  align-self: stretch;
}
</style>
