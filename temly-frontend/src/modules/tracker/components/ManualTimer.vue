<script setup lang="ts">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { api } from '@/common/api/client.ts'
import { useNotificationStore } from '@/common/stores/notification.ts'
import { hasTimeOverlap } from '@/modules/tracker/utils/history.ts'
import type { TimeEntryResponse, CreateTimeEntryRequest } from '@/modules/tracker/types.ts'
import ProjectSelect from '@/modules/projects/components/ProjectSelect.vue'
import DescriptionInput from './DescriptionInput.vue'
import TimeRangeInput from './TimeRangeInput.vue'

const { t } = useI18n()

const props = withDefaults(
  defineProps<{
    allEntries?: TimeEntryResponse[]
  }>(),
  {
    allEntries: () => []
  }
)

const emit = defineEmits<{
  (e: 'created'): void
}>()

const notify = useNotificationStore()

const description = ref('')
const selectedProjectId = ref<number | null>(null)
const isSubmitting = ref(false)
const validationError = ref('')

// Дефолтный интервал: последний час
const startTime = ref(dayjs().subtract(1, 'hour').minute(0).second(0).millisecond(0).toISOString())
const endTime = ref(dayjs().minute(0).second(0).millisecond(0).toISOString())

function onSaveTimeRange(range: { startTime: string; endTime: string }) {
  startTime.value = range.startTime
  endTime.value = range.endTime
  validationError.value = ''

  if (hasTimeOverlap(0, range.startTime, range.endTime, props.allEntries)) {
    validationError.value = t('tracker.overlapError')
  }
}

async function handleSubmit() {
  validationError.value = ''

  if (hasTimeOverlap(0, startTime.value, endTime.value, props.allEntries)) {
    validationError.value = t('tracker.overlapError')
    return
  }

  isSubmitting.value = true
  try {
    const payload: CreateTimeEntryRequest = {
      description: description.value.trim() || null,
      projectId: selectedProjectId.value,
      startTime: startTime.value,
      endTime: endTime.value
    }

    await api.post<TimeEntryResponse>('/timer/create', payload)
    
    description.value = ''
    notify.success(t('tracker.entryAdded'))
    emit('created')
  } catch (err: any) {
    notify.error(err.response?.data?.message || t('tracker.entrySaveError'))
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <div class="manual-timer-wrapper">
    <v-row align="center">
      <!-- 1. Описание задачи -->
      <v-col cols="12" md="5" class="py-1">
        <DescriptionInput
          v-model="description"
          density="comfortable"
          :placeholder="t('tracker.workedOn')"
        />
      </v-col>

      <!-- 2. Проект -->
      <v-col cols="12" md="3" class="py-1">
        <ProjectSelect
          v-model="selectedProjectId"
          density="comfortable"
        />
      </v-col>

      <!-- 3. Интервал времени и кнопка добавления -->
      <v-col cols="12" md="4" class="py-1 d-flex align-center justify-space-between justify-md-end actions-wrapper">
        <TimeRangeInput
          :start-time="startTime"
          :end-time="endTime"
          @save="onSaveTimeRange"
        />

        <v-btn
          color="primary"
          prepend-icon="mdi-plus"
          size="large"
          elevation="2"
          :loading="isSubmitting"
          class="font-weight-bold btn-add"
          @click="handleSubmit"
        >
          {{ t('tracker.add') }}
        </v-btn>
      </v-col>
    </v-row>

    <!-- Баннер ошибки валидации -->
    <v-slide-y-transition>
      <div v-if="validationError" class="manual-error-banner">
        <v-icon icon="mdi-alert-circle-outline" size="18" color="error" />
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

.actions-wrapper {
  gap: 1.25rem;
  flex-shrink: 0;
}

.btn-add {
  color: white !important;
  border-radius: 10px;
  min-width: 120px;
  flex-shrink: 0;
  text-transform: none;
  font-size: 1rem;
}

.manual-error-banner {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding-top: 0.5rem;
  margin-top: 0.5rem;
  border-top: 1px dashed rgba(239, 68, 68, 0.3);
  color: #ef4444;
  font-size: 0.85rem;
  font-weight: 500;
}
</style>