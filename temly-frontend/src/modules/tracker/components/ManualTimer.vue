<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { api } from '@/common/api/client'
import { useNotificationStore } from '@/common/stores/notification'
import { useQueryClient } from '@tanstack/vue-query'
import { refreshAfterApiError } from '@/common/api/apiErrors'
import { hasTimeOverlap } from '@/modules/tracker/utils/history'
import { resolveManualRange } from '@/modules/tracker/utils/timeInput'
import type { TimeEntryResponse, CreateTimeEntryRequest, SuggestedTask } from '@/modules/tracker/types'
import type { ProjectResponse } from '@/modules/projects/types'
import type { CreateTagRequest, TagResponse } from '@/modules/tags/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import ClientProjectSelector from '@/modules/projects/components/ClientProjectSelector.vue'
import TagSelector from '@/modules/tags/components/TagSelector.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DescriptionInput from './DescriptionInput.vue'
import TimeRangeInput from './TimeRangeInput.vue'

const workspaceStore = useWorkspaceStore()
const { t } = useI18n()

const props = withDefaults(
  defineProps<{
    allEntries?: TimeEntryResponse[]
    description?: string
    projectId?: number | null
    tagIds?: number[]
    projects?: ProjectResponse[]
    tags?: TagResponse[]
    maxTags?: number
    createTag?: (tag: CreateTagRequest) => TagResponse
    createEntry?: (entry: CreateTimeEntryRequest) => void
  }>(),
  {
    allEntries: () => [],
    description: '',
    projectId: null,
    tagIds: () => []
  }
)

const emit = defineEmits<{
  (e: 'update:description', value: string): void
  (e: 'update:projectId', value: number | null): void
  (e: 'update:tagIds', value: number[]): void
  (e: 'created'): void
}>()

const notify = useNotificationStore()
const queryClient = useQueryClient()

const isSubmitting = ref(false)
const validationError = ref('')

const currentHour = dayjs().startOf('hour')
const startTime = ref(currentHour.subtract(1, 'hour').toISOString())
const endTime = ref(currentHour.toISOString())

function onSaveTimeRange(input: { startTime: string; endTime: string }) {
  const range = resolveManualRange(input.startTime, input.endTime)
  startTime.value = range.startTime
  endTime.value = range.endTime
  validationError.value = ''

  if (hasTimeOverlap(0, range.startTime, range.endTime, props.allEntries)) {
    validationError.value = t('tracker.overlapError')
  }
}

function onTaskSelected(task: SuggestedTask) {
  emit('update:projectId', task.projectId)
  emit('update:tagIds', task.tagIds)
}

async function handleSubmit() {
  onSaveTimeRange({ startTime: startTime.value, endTime: endTime.value })
  if (validationError.value) return

  isSubmitting.value = true
  try {
    const payload: CreateTimeEntryRequest = {
      description: props.description.trim() || null,
      projectId: props.projectId,
      tagIds: props.tagIds,
      startTime: startTime.value,
      endTime: endTime.value
    }

    if (props.createEntry) props.createEntry(payload)
    else await api.post<TimeEntryResponse>('/timer/create', payload)

    emit('update:description', '')
    notify.success(t('tracker.entryAdded'))
    emit('created')
  } catch (err: unknown) {
    notify.error(getApiErrorMessage(err) || t('tracker.entrySaveError'))
    refreshAfterApiError(queryClient, err)
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <div class="manual-timer-wrapper">
    <v-row align="center">
      <!-- Описание -->
      <v-col cols="12" class="py-1">
        <DescriptionInput
          :model-value="props.description"
          density="comfortable"
          :placeholder="t('tracker.workedOn')"
          @update:model-value="emit('update:description', $event)"
          @task-selected="onTaskSelected"
        />
      </v-col>

      <!-- Проект -->
      <v-col cols="12" sm="7" md="5" lg="4" class="py-1">
        <ClientProjectSelector
          :projects="props.projects"
          :model-value="props.projectId"
          density="comfortable"
          @update:model-value="emit('update:projectId', $event)"
        />
      </v-col>

      <!-- Теги -->
      <v-col cols="12" sm="5" md="4" lg="3" class="py-1">
        <TagSelector
          :tags="props.tags"
          :max-tags="props.maxTags"
          :create-tag="props.createTag"
          :model-value="props.tagIds"
          density="comfortable"
          limit-entry-tags
          :allow-create="props.tags === undefined ? workspaceStore.canManageEntities : !!props.createTag"
          @update:model-value="emit('update:tagIds', $event)"
        />
      </v-col>

      <v-spacer class="d-none d-md-block" />

      <!-- Ввод времени и Кнопка Добавить -->
      <v-col cols="12" md="auto" class="py-1 d-flex align-center justify-space-between justify-md-end actions-wrapper">
        <div class="manual-time-picker">
          <TimeRangeInput
            :start-time="startTime"
            :end-time="endTime"
            @save="onSaveTimeRange"
          />
        </div>

        <BaseButton kind="primary" prepend-icon="mdi-plus" size="large" :loading="isSubmitting" class="timer-action" @click="handleSubmit"
        >
          {{ t('tracker.add') }}
        </BaseButton>
      </v-col>
    </v-row>

    <!-- Баннер ошибки -->
    <v-slide-y-transition>
      <div v-if="validationError" class="manual-error-banner">
        <v-icon icon="mdi-alert-circle-outline" size="18" color="semantic-danger" />
        <span>{{ validationError }}</span>
      </div>
    </v-slide-y-transition>
  </div>
</template>

<style scoped>
.manual-timer-wrapper {
  position: relative;
  width: 100%;
}

.manual-time-picker :deep(.time-cell) {
  width: 48px;
  height: 44px;
  font-size: 1.3rem;
  border-radius: 8px;
}

.manual-error-banner {
  display: flex;
  gap: var(--space-2);
  align-items: flex-start;
  margin-top: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border: 1px solid color-mix(in srgb, var(--semantic-danger) 48%, var(--border));
  border-radius: var(--radius-menu);
  background: color-mix(in srgb, var(--semantic-danger) 14%, var(--surface));
  color: var(--text-primary);
  font-family: var(--v-font-body);
  font-size: var(--type-secondary-size);
  font-weight: 500;
  line-height: 1.45;
}
</style>
