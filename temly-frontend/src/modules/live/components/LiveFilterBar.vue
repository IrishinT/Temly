<script setup lang="ts">
import FormControls from '@/common/components/FormControls.vue'
import { computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { getVuetifyRaw, type SelectOption } from '@/common/utils/vuetifyItems'
import type { LiveFilterState, LiveSummaryDto } from '../types'
import type { ClientResponse, ProjectResponse } from '@/modules/projects/types'

const props = defineProps<{
  filters: LiveFilterState
  summary: LiveSummaryDto
  options?: { clients: ClientResponse[]; projects: ProjectResponse[] }
}>()
const emit = defineEmits<{ (e: 'update:filters', value: LiveFilterState): void }>()

// Фильтры принадлежат родителю: компонент отправляет новое состояние, а не меняет props
function patch(values: Partial<LiveFilterState>) {
  emit('update:filters', { ...props.filters, ...values })
}

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const getEntityColor = useEntityColor()

// 1. Загрузка клиентов
const { data: loadedClients } = useQuery({
  queryKey: ['clients', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<ClientResponse[]>('/clients?includeArchived=true')
    return res.data
  },
  enabled: computed(() => !props.options && !!workspaceStore.activeWorkspaceId && workspaceStore.canViewLive)
})

// 2. Загрузка проектов
const { data: loadedProjects } = useQuery({
  queryKey: ['projects', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<ProjectResponse[]>('/projects?includeArchived=true')
    return res.data
  },
  enabled: computed(() => !props.options && !!workspaceStore.activeWorkspaceId && workspaceStore.canViewLive)
})
const clients = computed(() => props.options?.clients ?? loadedClients.value)
const projects = computed(() => props.options?.projects ?? loadedProjects.value)

// Проекты, доступные с учетом выбранного клиента
const availableProjects = computed(() => {
  if (!projects.value) return []
  if (!props.filters.clientId) return projects.value
  return projects.value.filter((p) => p.clientId === props.filters.clientId)
})

// Опции клиентов с разделением архивных
const clientOptions = computed(() => {
  const list = clients.value || []
  const active = list.filter((c) => !c.isArchived)
  const archived = list.filter((c) => c.isArchived)
  if (archived.length === 0) return active
  return [...active, { isHeader: true, id: -1, name: t('common.inArchive') }, ...archived]
})

// Опции проектов с разделением архивных
const projectOptions = computed(() => {
  const list = availableProjects.value || []
  const active = list.filter((p) => !p.isArchived)
  const archived = list.filter((p) => p.isArchived)
  if (archived.length === 0) return active
  return [...active, { isHeader: true, id: -1, name: t('common.inArchive') }, ...archived]
})

// Если сменился клиент, а выбранный проект к нему не относится — сбрасываем проект
watch(
  () => props.filters.clientId,
  (newClientId) => {
    if (newClientId && props.filters.projectId) {
      const proj = projects.value?.find((p) => p.id === props.filters.projectId)
      if (proj && proj.clientId !== newClientId) {
        patch({ projectId: null })
      }
    }
  }
)

function getRaw(item: unknown): SelectOption {
  return getVuetifyRaw<SelectOption | undefined>(item) ?? {}
}
</script>

<template>
  <FormControls fill="light" typography="control" menu-typography="menu">
    <div class="live-filters mb-4">
      <!-- Индикатор онлайна команды -->
      <div class="d-flex align-center ga-3">
        <div class="active-badge d-flex align-center ga-2">
          <span class="live-pulse-dot"></span>
          <span class="text-body-2 font-weight-bold text-active">
            {{ t('live.activeCount', { active: summary.activeMembersCount, total: summary.totalMembersCount }) }}
          </span>
        </div>
      </div>

      <!-- Управление (Клиент -> Проект -> Поиск) -->
      <div class="d-flex align-center ga-3 min-w-0">
        <!-- 1. Фильтр по клиентам -->
        <v-select
          :model-value="filters.clientId"
          @update:model-value="patch({ clientId: $event })"
          :items="clientOptions"
          item-title="name"
          item-value="id"
          density="compact"
          variant="outlined"
          hide-details
          clearable
          :placeholder="t('live.allClients')"
          prepend-inner-icon="mdi-domain"
          :menu-props="{ contentClass: 'selection-menu selection-menu--report ui-type-menu' }"
          class="filter-select"
        >
          <template #item="{ props: itemProps, item }">
            <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
              <v-divider class="mb-2 opacity-20" />
              <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis">
                {{ t('common.inArchive') }}
              </span>
            </div>
            <v-list-item v-else v-bind="itemProps" :title="''">
              <div class="d-flex align-center ga-2">
                <span
                  class="color-dot"
                  :style="{ backgroundColor: getEntityColor(getRaw(item).color) }"
                ></span>
                <span>{{ getRaw(item).name }}</span>
              </div>
            </v-list-item>
          </template>
        </v-select>

        <!-- 2. Фильтр по проектам -->
        <v-select
          :model-value="filters.projectId"
          @update:model-value="patch({ projectId: $event })"
          :items="projectOptions"
          item-title="name"
          item-value="id"
          density="compact"
          variant="outlined"
          hide-details
          clearable
          :placeholder="t('live.allProjects')"
          prepend-inner-icon="mdi-folder-outline"
          :menu-props="{ contentClass: 'selection-menu selection-menu--report ui-type-menu' }"
          class="filter-select"
        >
          <template #item="{ props: itemProps, item }">
            <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
              <v-divider class="mb-2 opacity-20" />
              <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis">
                {{ t('common.inArchive') }}
              </span>
            </div>
            <v-list-item v-else v-bind="itemProps" :title="''">
              <div class="d-flex align-center ga-2">
                <span
                  class="color-dot"
                  :style="{ backgroundColor: getEntityColor(getRaw(item).clientColor) }"
                ></span>
                <span>{{ getRaw(item).name }}</span>
              </div>
            </v-list-item>
          </template>
        </v-select>

        <!-- 3. Поиск по сотрудникам и задачам -->
        <v-text-field
          :model-value="filters.searchQuery"
          @update:model-value="patch({ searchQuery: $event })"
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
  </FormControls>
</template>

<style scoped>
.live-filters {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  align-items: center;
  gap: var(--space-4);
}
.active-badge {
  background: color-mix(in srgb, var(--semantic-success) 10%, transparent);
  border: 1px solid color-mix(in srgb, var(--semantic-success) 28%, transparent);
  padding: var(--space-1-5) var(--space-3);
  border-radius: var(--radius-control);
  color: var(--semantic-success);
}
.live-pulse-dot {
  width: var(--space-2);
  height: var(--space-2);
  background: var(--semantic-success);
  border-radius: 50%;
  animation: live-pulse 2s infinite;
}
.filter-select, .filter-search { min-width: 0; flex: 1; }
.filter-search { flex-grow: 1.4; }
.color-dot { width: var(--space-2); height: var(--space-2); border-radius: 50%; flex-shrink: 0; }
.min-w-0 { min-width: 0; }
</style>

<style>
@keyframes live-pulse {
  0% { transform: scale(0.95); box-shadow: 0 0 0 0 color-mix(in srgb, var(--semantic-success) 58%, transparent); }
  70% { transform: scale(1); box-shadow: 0 0 0 5px transparent; }
  100% { transform: scale(0.95); box-shadow: 0 0 0 0 transparent; }
}
</style>
