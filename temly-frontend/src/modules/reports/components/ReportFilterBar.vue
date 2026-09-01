<script setup lang="ts">
import { ref, watch, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { useDebounceFn } from '@vueuse/core'
import { VueDatePicker } from '@vuepic/vue-datepicker'
import '@vuepic/vue-datepicker/dist/main.css'

import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { ReportFilterState } from '../types'
import type { ProjectResponse } from '@/modules/projects/types'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'
import { currentDateLocale } from '@/common/locales'

const props = defineProps<{
  filters: ReportFilterState
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

// --- 1. Поиск ---
const localSearch = ref(props.filters.searchQuery)
const updateSearch = useDebounceFn((val: string) => {
  props.filters.searchQuery = val || ''
}, 400)
watch(localSearch, (newVal) => updateSearch(newVal))

// Синхронизация при внешнем сбросе
watch(() => props.filters.searchQuery, (newVal) => {
  if (newVal !== localSearch.value) localSearch.value = newVal
})

// --- 2. Даты и Пресеты ---
const presetGenerators = {
  today: () => [dayjs().startOf('day'), dayjs().endOf('day')],
  yesterday: () => [dayjs().subtract(1, 'day').startOf('day'), dayjs().subtract(1, 'day').endOf('day')],
  thisWeek: () => [dayjs().startOf('isoWeek'), dayjs().endOf('isoWeek')],
  lastWeek: () => [dayjs().subtract(1, 'week').startOf('isoWeek'), dayjs().subtract(1, 'week').endOf('isoWeek')],
  thisMonth: () => [dayjs().startOf('month'), dayjs().endOf('month')],
  lastMonth: () => [dayjs().subtract(1, 'month').startOf('month'), dayjs().subtract(1, 'month').endOf('month')],
  thisYear: () => [dayjs().startOf('year'), dayjs().endOf('year')],
  lastYear: () => [dayjs().subtract(1, 'year').startOf('year'), dayjs().subtract(1, 'year').endOf('year')],
}

const presetsList = computed(() => [
  { title: t('reports.presets.today'), value: 'today' },
  { title: t('reports.presets.yesterday'), value: 'yesterday' },
  { title: t('reports.presets.thisWeek'), value: 'thisWeek' },
  { title: t('reports.presets.lastWeek'), value: 'lastWeek' },
  { title: t('reports.presets.thisMonth'), value: 'thisMonth' },
  { title: t('reports.presets.lastMonth'), value: 'lastMonth' },
  { title: t('reports.presets.thisYear'), value: 'thisYear' },
  { title: t('reports.presets.lastYear'), value: 'lastYear' },
  { title: t('reports.presets.custom'), value: 'custom' },
])

const selectedPreset = computed({
  get() {
    const fromStr = dayjs(props.filters.from).format('YYYY-MM-DD')
    const toStr = dayjs(props.filters.to).format('YYYY-MM-DD')
    for (const [key, getRange] of Object.entries(presetGenerators)) {
      const [start, end] = getRange()
      if (start.format('YYYY-MM-DD') === fromStr && end.format('YYYY-MM-DD') === toStr) return key
    }
    return 'custom'
  },
  set(val) {
    if (val !== 'custom' && presetGenerators[val as keyof typeof presetGenerators]) {
      const [start, end] = presetGenerators[val as keyof typeof presetGenerators]()
      props.filters.from = start.toISOString()
      props.filters.to = end.toISOString()
    }
  }
})

const dateRange = computed({
  get: () => [new Date(props.filters.from), new Date(props.filters.to)],
  set(val: [Date, Date] | null) {
    if (val && val.length === 2) {
      props.filters.from = dayjs(val[0]).startOf('day').toISOString()
      props.filters.to = dayjs(val[1]).endOf('day').toISOString()
    }
  }
})

const formattedDateRange = computed(() => {
  const from = props.filters.from
  const to = props.filters.to
  if (!from) return ''
  const start = dayjs(from).format('DD.MM.YYYY')
  const end = to ? dayjs(to).format('DD.MM.YYYY') : start
  return `${start} — ${end}`
})

// --- 3. Данные для Проектов и Участников ---
const { data: projects } = useQuery({
  queryKey: ['projects'],
  queryFn: async () => {
    const res = await api.get<ProjectResponse[]>('/projects')
    return res.data
  }
})

const isPersonal = computed(() => workspaceStore.isCurrentPersonal)
const canFilterUsers = computed(() => !isPersonal.value && workspaceStore.canManageWorkspace)

const { data: members } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<WorkspaceMemberResponse[]>('/members')
    return res.data
  },
  enabled: canFilterUsers
})

// Проверка наличия активных фильтров (для кнопки сброса)
const hasActiveFilters = computed(() => {
  return props.filters.projectIds.length > 0 || 
         props.filters.userIds.length > 0 || 
         props.filters.searchQuery.trim().length > 0
})

function resetFilters() {
  props.filters.projectIds = []
  props.filters.userIds = []
  props.filters.searchQuery = ''
  localSearch.value = ''
}
</script>

<template>
  <v-card class="filter-panel pa-4 rounded-xl border" elevation="0">
    <!-- РЯД 1: Основные фильтры дат, проектов и участников -->
    <div class="d-flex flex-wrap align-center ga-3">
      <!-- Пресеты -->
      <div class="filter-item preset-select">
        <v-select
          v-model="selectedPreset"
          :items="presetsList"
          item-title="title"
          item-value="value"
          density="compact"
          variant="outlined"
          hide-details
          prepend-inner-icon="mdi-format-list-bulleted"
        ></v-select>
      </div>

      <!-- Календарь -->
      <div class="filter-item date-picker-wrapper">
          <VueDatePicker
            v-model="dateRange"
            range
            dark
            auto-apply
            :locale="currentDateLocale"
            :enable-time-picker="false"
            :time-config="{ enableTimePicker: false }"
            teleport="body"
            class="custom-dp"
          >
          <template #trigger>
            <v-text-field
              :model-value="formattedDateRange"
              readonly
              density="compact"
              variant="outlined"
              hide-details
              prepend-inner-icon="mdi-calendar-range"
              class="pointer-cursor"
            ></v-text-field>
          </template>
        </VueDatePicker>
      </div>

      <!-- Проекты -->
      <div class="filter-item multiselect">
        <v-select
          v-model="filters.projectIds"
          :items="projects || []"
          item-title="name"
          item-value="id"
          density="compact"
          variant="outlined"
          hide-details
          multiple
          clearable
          :placeholder="t('reports.filters.allProjects')"
          prepend-inner-icon="mdi-folder-outline"
        >
          <template #selection="{ item, index }">
            <span v-if="index === 0" class="text-truncate" style="max-width: 110px;">
              {{ item.name }}
            </span>
            <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">
              (+{{ filters.projectIds.length - 1 }})
            </span>
          </template>
        </v-select>
      </div>

      <!-- Участники -->
      <div v-if="canFilterUsers" class="filter-item multiselect">
        <v-select
          v-model="filters.userIds"
          :items="members || []"
          item-title="email"
          item-value="userId"
          density="compact"
          variant="outlined"
          hide-details
          multiple
          clearable
          :placeholder="t('reports.filters.allMembers')"
          prepend-inner-icon="mdi-account-group-outline"
        >
          <template #selection="{ item, index }">
            <span v-if="index === 0" class="text-truncate" style="max-width: 110px;">
              {{ (item.email || '').split('@')[0] }}
            </span>
            <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">
              (+{{ filters.userIds.length - 1 }})
            </span>
          </template>
        </v-select>
      </div>
    </div>

    <v-divider class="my-3 opacity-20"></v-divider>

    <!-- РЯД 2: Просторный поиск + сброс -->
    <div class="d-flex align-center justify-space-between flex-wrap ga-3">
      <div class="search-wrapper flex-grow-1">
        <v-text-field
          v-model="localSearch"
          :placeholder="t('reports.searchPlaceholder')"
          density="compact"
          variant="outlined"
          hide-details
          prepend-inner-icon="mdi-magnify"
          clearable
          class="search-field"
        ></v-text-field>
      </div>

      <v-btn
        v-if="hasActiveFilters"
        variant="text"
        color="medium-emphasis"
        size="small"
        prepend-icon="mdi-filter-remove-outline"
        class="text-none font-weight-medium"
        @click="resetFilters"
      >
        {{ t('reports.filters.reset') }}
      </v-btn>
    </div>
  </v-card>
</template>

<style scoped>
.filter-panel {
  background: var(--code-bg) !important;
  border-color: var(--border) !important;
}

.filter-panel :deep(.v-field) {
  background-color: var(--card-bg) !important;
  border-radius: 8px;
  color: var(--text-h);
  font-size: 0.9rem;
}

.filter-panel :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

.filter-item {
  flex: 1 1 auto;
}

.preset-select {
  max-width: 220px;
  min-width: 200px;
}

.date-picker-wrapper {
  max-width: 240px;
  min-width: 220px;
}

.multiselect {
  max-width: 260px;
  min-width: 190px;
}

.search-wrapper {
  min-width: 240px;
}

.search-field :deep(.v-field) {
  background-color: rgba(255, 255, 255, 0.03) !important;
}

.pointer-cursor :deep(.v-field) {
  cursor: pointer !important;
}

.custom-dp {
  --dp-background-color: var(--card-bg);
  --dp-text-color: var(--text-h);
  --dp-border-color: rgba(255, 255, 255, 0.2);
  --dp-border-color-hover: rgba(255, 255, 255, 0.5);
  --dp-primary-color: var(--accent);
  --dp-border-radius: 8px;
  font-family: inherit;
}
</style>