<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import type { LiveFilterState, LiveSummaryDto } from '../types'
import type { ProjectResponse } from '@/modules/projects/types'

const props = defineProps<{
  filters: LiveFilterState
  summary: LiveSummaryDto
}>()

const { t } = useI18n()

// Загружаем список проектов для фильтра
const { data: projects } = useQuery({
  queryKey: ['projects'],
  queryFn: async () => {
    const res = await api.get<ProjectResponse[]>('/projects')
    return res.data
  }
})
</script>

<template>
  <div class="d-flex align-center justify-space-between flex-wrap ga-4 mb-4">
    
    <!-- Индикатор онлайна команды -->
    <div class="d-flex align-center ga-3">
      <div class="active-badge d-flex align-center ga-2">
        <span class="live-pulse-dot"></span>
        <span class="text-body-2 font-weight-bold text-active">
          {{ t('live.activeCount', { active: summary.activeMembersCount, total: summary.totalMembersCount }) }}
        </span>
      </div>
    </div>

    <!-- Управление (Проект и Поиск) -->
    <div class="d-flex align-center ga-3 flex-wrap">
      <v-select
        v-model="filters.projectId"
        :items="projects || []"
        item-title="name"
        item-value="id"
        density="compact"
        variant="outlined"
        hide-details
        clearable
        :placeholder="t('live.allProjects')"
        prepend-inner-icon="mdi-folder-outline"
        class="filter-select"
      />

      <v-text-field
        v-model="filters.searchQuery"
        :placeholder="t('live.searchPlaceholder')"
        density="compact"
        variant="outlined"
        hide-details
        prepend-inner-icon="mdi-magnify"
        clearable
        class="filter-search"
      />
    </div>

  </div>
</template>

<style scoped>
.active-badge {
  background: rgba(34, 197, 94, 0.1);
  border: 1px solid rgba(34, 197, 94, 0.2);
  padding: 6px 12px;
  border-radius: 8px;
}

.text-active { color: #22c55e; }

.live-pulse-dot {
  width: 8px;
  height: 8px;
  background-color: #22c55e;
  border-radius: 50%;
  animation: pulse-green 2s infinite;
}

@keyframes pulse-green {
  0% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.7); }
  70% { transform: scale(1); box-shadow: 0 0 0 6px rgba(34, 197, 94, 0); }
  100% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(34, 197, 94, 0); }
}

.filter-select {
  width: 200px;
}
.filter-search {
  width: 340px;
}

:deep(.v-field) {
  background-color: var(--code-bg) !important;
  border-radius: 8px;
  color: var(--text-h);
  font-size: 0.9rem;
}
:deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}
</style>