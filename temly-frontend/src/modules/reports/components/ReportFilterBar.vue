<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { VueDatePicker } from '@vuepic/vue-datepicker'
import '@vuepic/vue-datepicker/dist/main.css'

import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { currentDateLocale } from '@/common/locales'
import { getPaletteColorHex, hexToRgba } from '@/common/utils/colors'

import type { ReportFilterState } from '../types'
import type { ClientResponse } from '@/modules/clients/types'
import type { ProjectResponse } from '@/modules/projects/types'
import type { TagResponse } from '@/modules/tags/types'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'

const props = defineProps<{ filters: ReportFilterState }>()
const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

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
  const start = dayjs(props.filters.from).format('DD.MM.YYYY')
  const end = props.filters.to ? dayjs(props.filters.to).format('DD.MM.YYYY') : start
  return `${start} — ${end}`
})

const { data: clients } = useQuery({ 
  queryKey: ['clients', 'all', workspaceStore.activeWorkspaceId], 
  queryFn: async () => (await api.get<ClientResponse[]>('/clients?includeArchived=true')).data,
  enabled: computed(() => !!workspaceStore.activeWorkspaceId)
})

const { data: projects } = useQuery({ 
  queryKey: ['projects', 'all', workspaceStore.activeWorkspaceId], 
  queryFn: async () => (await api.get<ProjectResponse[]>('/projects?includeArchived=true')).data,
  enabled: computed(() => !!workspaceStore.activeWorkspaceId)
})

const { data: tags } = useQuery({ 
  queryKey: ['tags', workspaceStore.activeWorkspaceId], 
  queryFn: async () => (await api.get<TagResponse[]>('/tags')).data,
  enabled: computed(() => !!workspaceStore.activeWorkspaceId)
})

const isPersonal = computed(() => workspaceStore.isCurrentPersonal)
const canFilterUsers = computed(() => !isPersonal.value && workspaceStore.canManageWorkspace)

const { data: members } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<WorkspaceMemberResponse[]>('/members')).data,
  enabled: canFilterUsers
})

const availableProjects = computed(() => {
  if (!projects.value) return []
  if (props.filters.clientIds.length === 0) return projects.value
  return projects.value.filter(p => p.clientId && props.filters.clientIds.includes(p.clientId))
})

const hasActiveFilters = computed(() => 
  props.filters.clientIds.length > 0 || props.filters.projectIds.length > 0 || props.filters.tagIds.length > 0 || props.filters.userIds.length > 0
)

const clientOptions = computed(() => {
  const list = clients.value || []
  const active = list.filter(c => !c.isArchived)
  const archived = list.filter(c => c.isArchived)

  if (archived.length === 0) return active
  return [
    ...active,
    { isHeader: true, id: -1, name: 'В архиве' },
    ...archived
  ]
})

const projectOptions = computed(() => {
  const list = availableProjects.value || []
  const active = list.filter(p => !p.isArchived)
  const archived = list.filter(p => p.isArchived)

  if (archived.length === 0) return active
  return [
    ...active,
    { isHeader: true, id: -1, name: 'В архиве' },
    ...archived
  ]
})

function resetFilters() {
  props.filters.clientIds = []
  props.filters.projectIds = []
  props.filters.tagIds = []
  props.filters.userIds = []
}

function getRaw(item: any): any {
  return item?.raw || item || {}
}
</script>

<template>
  <v-card class="filter-panel pa-4 rounded-xl border d-flex flex-column ga-3" elevation="0">
    <div class="d-flex align-center flex-wrap ga-3 mb-3">
      <div class="preset-select">
        <v-select v-model="selectedPreset" :items="presetsList" item-title="title" item-value="value" density="compact" variant="outlined" hide-details prepend-inner-icon="mdi-format-list-bulleted" />
      </div>

      <div class="date-picker-wrapper">
        <VueDatePicker v-model="dateRange" range dark auto-apply :locale="currentDateLocale" :enable-time-picker="false" teleport="body" class="custom-dp">
          <template #trigger>
            <v-text-field :model-value="formattedDateRange" readonly density="compact" variant="outlined" hide-details prepend-inner-icon="mdi-calendar-range" class="pointer-cursor" />
          </template>
        </VueDatePicker>
      </div>

      <v-spacer></v-spacer>

      <v-btn v-if="hasActiveFilters" variant="text" color="medium-emphasis" size="small" prepend-icon="mdi-filter-remove-outline" class="text-none font-weight-medium" @click="resetFilters">
        {{ t('reports.filters.reset') }}
      </v-btn>
    </div>

    <div class="d-flex align-center flex-wrap ga-3">
      <div class="multiselect">
        <v-select v-model="filters.clientIds" :items="clientOptions" item-title="name" item-value="id" density="compact" variant="outlined" hide-details multiple clearable placeholder="Все клиенты" prepend-inner-icon="mdi-domain">
          <template #selection="{ item, index }">
            <span v-if="index === 0" class="text-truncate" style="max-width: 140px;" :style="{ color: getPaletteColorHex(getRaw(item).color) }">{{ getRaw(item).name }}</span>
            <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.clientIds.length - 1 }})</span>
          </template>
          <template #item="{ props, item }">
            <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
              <v-divider class="mb-2 opacity-20" />
              <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis">
                {{ getRaw(item).name }}
              </span>
            </div>
            <v-list-item v-else v-bind="props" :title="''">
              <div class="d-flex align-center ga-2">
                <span class="color-dot" :style="{ backgroundColor: getPaletteColorHex(getRaw(item).color) }"></span>
                <span>{{ getRaw(item).name }}</span>
              </div>
            </v-list-item>
          </template>
        </v-select>
      </div>

      <div class="multiselect">
        <v-select v-model="filters.projectIds" :items="projectOptions" item-title="name" item-value="id" density="compact" variant="outlined" hide-details multiple clearable placeholder="Все проекты" prepend-inner-icon="mdi-folder-outline">
          <template #selection="{ item, index }">
            <span v-if="index === 0" class="text-truncate" style="max-width: 140px;">{{ getRaw(item).name }}</span>
            <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.projectIds.length - 1 }})</span>
          </template>
          <template #item="{ props, item }">
            <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
              <v-divider class="mb-2 opacity-20" />
              <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis">
                {{ getRaw(item).name }}
              </span>
            </div>
            <v-list-item v-else v-bind="props" :title="''">
              <div class="d-flex align-center ga-2">
                <span class="color-dot" :style="{ backgroundColor: getPaletteColorHex(getRaw(item).clientColor) }"></span>
                <span>{{ getRaw(item).name }}</span>
              </div>
            </v-list-item>
          </template>
        </v-select>
      </div>

      <div class="multiselect">
        <v-select v-model="filters.tagIds" :items="tags || []" item-title="name" item-value="id" density="compact" variant="outlined" hide-details multiple clearable placeholder="Все теги" prepend-inner-icon="mdi-tag-outline">
          <template #selection="{ item, index }">
            <span v-if="index === 0" class="text-truncate" style="max-width: 140px;">{{ getRaw(item).name }}</span>
            <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.tagIds.length - 1 }})</span>
          </template>
          <template #item="{ props, item }">
            <v-list-item v-bind="props" :title="''">
              <div class="tag-badge text-truncate" :style="{ color: getPaletteColorHex(getRaw(item).color), backgroundColor: hexToRgba(getPaletteColorHex(getRaw(item).color), 0.15) }">
                {{ getRaw(item).name }}
              </div>
            </v-list-item>
          </template>
        </v-select>
      </div>

      <div v-if="canFilterUsers" class="multiselect">
        <v-select v-model="filters.userIds" :items="members || []" item-title="email" item-value="userId" density="compact" variant="outlined" hide-details multiple clearable placeholder="Все участники" prepend-inner-icon="mdi-account-group-outline">
          <template #selection="{ item, index }">
            <span v-if="index === 0" class="text-truncate" style="max-width: 140px;">{{ (getRaw(item).email || '').split('@')[0] }}</span>
            <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.userIds.length - 1 }})</span>
          </template>
        </v-select>
      </div>
    </div>
  </v-card>
</template>

<style scoped>
.filter-panel { background: var(--code-bg) !important; border-color: var(--border) !important; display: block; }
.filter-panel :deep(.v-field) { background-color: var(--card-bg) !important; border-radius: 8px; color: var(--text-h); font-size: 0.9rem; }
.filter-panel :deep(.v-field__outline) { --v-field-border-opacity: 0.2; }

.preset-select { width: 195px; flex-shrink: 0; }
.date-picker-wrapper { width: 255px; flex-shrink: 0; }
.multiselect { width: 210px; max-width: 230px; flex: 1 1 auto; }

.color-dot { width: 8px; height: 8px; border-radius: 50%; display: inline-block; }
.tag-badge { border-radius: 6px; padding: 2px 8px; font-size: 0.8rem; font-weight: 700; max-width: 100%; display: inline-block; }
.opacity-60 { opacity: 0.6; }
.pointer-cursor :deep(.v-field) { cursor: pointer !important; }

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