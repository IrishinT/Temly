<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { getPaletteColorHex } from '@/common/utils/colors'
import { buildDisplayNames } from '@/common/utils/displayNames'
import { getVuetifyRaw, type SelectOption } from '@/common/utils/vuetifyItems'

import type { ReportFilterState } from '../../types'
import type { ClientResponse, ProjectResponse } from '@/modules/projects/types'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'
import type { TagResponse } from '@/modules/tags/types'

import TagSelector from '@/modules/tags/components/TagSelector.vue'
import DateRangePresetPicker from '../DateRangePresetPicker.vue'

const props = defineProps<{
  filters: ReportFilterState
  options?: { clients: ClientResponse[]; projects: ProjectResponse[]; members: WorkspaceMemberResponse[]; tags: TagResponse[] }
}>()
const emit = defineEmits<{ (e: 'update:filters', value: ReportFilterState): void }>()

// Фильтры принадлежат родителю: компонент отправляет новое состояние, а не меняет props
function patch(values: Partial<ReportFilterState>) {
  emit('update:filters', { ...props.filters, ...values })
}
const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

const canAccess = computed(() => workspaceStore.canViewReports)

const { data: loadedClients } = useQuery({
  queryKey: ['clients', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<ClientResponse[]>('/clients?includeArchived=true')).data,
  enabled: computed(() => !props.options && !!workspaceStore.activeWorkspaceId && canAccess.value)
})

const { data: loadedProjects } = useQuery({
  queryKey: ['projects', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<ProjectResponse[]>('/projects?includeArchived=true')).data,
  enabled: computed(() => !props.options && !!workspaceStore.activeWorkspaceId && canAccess.value)
})

const canFilterUsers = computed(() => props.options !== undefined || workspaceStore.canViewTeamAnalytics)

const { data: loadedMembers } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<WorkspaceMemberResponse[]>('/members')).data,
  enabled: computed(() => !props.options && canFilterUsers.value && canAccess.value)
})
const clients = computed(() => props.options?.clients ?? loadedClients.value)
const projects = computed(() => props.options?.projects ?? loadedProjects.value)
const members = computed(() => props.options?.members ?? loadedMembers.value)

// Пункты фильтра участников: значение — userId, подпись — имя (с почтой при совпадении имён)
const memberItems = computed(() => {
  const list = members.value || []
  const names = buildDisplayNames(list.map((m) => ({ userId: m.userId, userName: m.userName, email: m.email })))
  return list.map((m) => ({ userId: m.userId, title: names.get(m.userId) ?? m.userName }))
})

const availableProjects = computed(() => {
  if (!projects.value) return []
  if (props.filters.clientIds.length === 0) return projects.value
  return projects.value.filter(p => p.clientId && props.filters.clientIds.includes(p.clientId))
})

// Выключенные записи без проекта — тоже активный фильтр (по умолчанию они включены)
const hasActiveFilters = computed(() =>
  props.filters.clientIds.length > 0 || props.filters.projectIds.length > 0 || props.filters.tagIds.length > 0 || props.filters.userIds.length > 0 || !props.filters.includeWithoutProject
)

const clientOptions = computed(() => {
  const list = clients.value || []
  const active = list.filter(c => !c.isArchived)
  const archived = list.filter(c => c.isArchived)
  if (archived.length === 0) return active
  return [...active, { isHeader: true, id: -1, name: t('common.inArchive') }, ...archived]
})

const projectOptions = computed(() => {
  const list = availableProjects.value || []
  const active = list.filter(p => !p.isArchived)
  const archived = list.filter(p => p.isArchived)
  if (archived.length === 0) return active
  return [...active, { isHeader: true, id: -1, name: t('common.inArchive') }, ...archived]
})

function resetFilters() {
  patch({ clientIds: [], projectIds: [], tagIds: [], userIds: [], includeWithoutProject: true })
}

function getRaw(item: unknown): SelectOption {
  return getVuetifyRaw<SelectOption | undefined>(item) ?? {}
}

// Записи без проекта не учитываются при фильтре по клиенту или проекту, поэтому переключатель блокируем
const includeSwitchDisabled = computed(
  () => props.filters.clientIds.length > 0 || props.filters.projectIds.length > 0
)

function toggleIncludeWithoutProject() {
  if (includeSwitchDisabled.value) return
  patch({ includeWithoutProject: !props.filters.includeWithoutProject })
}
</script>

<template>
  <v-card class="filter-panel pa-4 rounded-xl border d-flex flex-column ga-3" elevation="0">
    <div class="d-flex align-center flex-wrap ga-3 mb-3">
      <DateRangePresetPicker
        :from="filters.from"
        :to="filters.to"
        @update:from="patch({ from: $event })"
        @update:to="patch({ to: $event })"
      />

      <v-spacer></v-spacer>

      <v-btn
        variant="tonal"
        color="medium-emphasis"
        size="small"
        prepend-icon="mdi-filter-remove-outline"
        class="text-none font-weight-medium px-3"
        :disabled="!hasActiveFilters"
        @click="resetFilters"
      >
        {{ t('reports.filters.reset') }}
      </v-btn>
    </div>

    <!-- Селекторы Клиентов, Проектов, Тегов и Пользователей -->
    <div class="d-flex align-center flex-wrap ga-3">
      <div class="multiselect">
        <v-select
          :model-value="filters.clientIds"
          @update:model-value="patch({ clientIds: $event })"
          :items="clientOptions"
          item-title="name"
          item-value="id"
          density="compact"
          variant="outlined"
          hide-details
          multiple
          clearable
          :placeholder="t('reports.filters.allClients')"
          prepend-inner-icon="mdi-domain"
        >
          <template #selection="{ item, index }">
            <span v-if="index === 0" class="text-truncate" style="max-width: 140px;" :style="{ color: getPaletteColorHex(getRaw(item).color) }">{{ getRaw(item).name }}</span>
            <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.clientIds.length - 1 }})</span>
          </template>
          <template #item="{ props: itemProps, item }">
            <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
              <v-divider class="mb-2 opacity-20" />
              <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis">{{ getRaw(item).name }}</span>
            </div>
            <v-list-item v-else v-bind="itemProps" :title="''">
              <div class="d-flex align-center ga-2">
                <span class="color-dot" :style="{ backgroundColor: getPaletteColorHex(getRaw(item).color) }"></span>
                <span>{{ getRaw(item).name }}</span>
              </div>
            </v-list-item>
          </template>
        </v-select>
      </div>

      <div class="multiselect multiselect-expanded">
        <v-select
          :model-value="filters.projectIds"
          @update:model-value="patch({ projectIds: $event })"
          :items="projectOptions"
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
            <span v-if="index === 0" class="text-truncate" style="max-width: 180px;">{{ getRaw(item).name }}</span>
            <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.projectIds.length - 1 }})</span>
          </template>
          <template #item="{ props: itemProps, item }">
            <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
              <v-divider class="mb-2 opacity-20" />
              <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis">{{ getRaw(item).name }}</span>
            </div>
            <v-list-item v-else v-bind="itemProps" :title="''">
              <div class="d-flex align-center ga-2">
                <span class="color-dot" :style="{ backgroundColor: getPaletteColorHex(getRaw(item).clientColor) }"></span>
                <span>{{ getRaw(item).name }}</span>
              </div>
            </v-list-item>
          </template>
        </v-select>
      </div>

      <div class="multiselect">
        <TagSelector
          :tags="props.options?.tags"
          :model-value="filters.tagIds"
          @update:model-value="patch({ tagIds: $event })"
          density="compact"
          :placeholder="t('tags.allTags')"
          :allow-create="false"
          :hide-search="true"
        />
      </div>

      <div v-if="canFilterUsers" class="multiselect multiselect-expanded">
        <v-select
          :model-value="filters.userIds"
          @update:model-value="patch({ userIds: $event })"
          :items="memberItems"
          item-title="title"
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
            <span v-if="index === 0" class="text-truncate" style="max-width: 180px;">{{ item.title }}</span>
            <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.userIds.length - 1 }})</span>
          </template>
        </v-select>
      </div>

      <!-- Записи без проекта учитываются только без фильтра по клиенту и проекту: при фильтре они отсекаются -->
      <div
        class="include-toggle"
        :class="{ 'is-on': filters.includeWithoutProject, 'is-disabled': includeSwitchDisabled }"
        role="switch"
        :aria-checked="filters.includeWithoutProject"
        :aria-disabled="includeSwitchDisabled"
        :tabindex="includeSwitchDisabled ? -1 : 0"
        :title="includeSwitchDisabled ? t('reports.filters.includeWithoutProjectHint') : undefined"
        @click="toggleIncludeWithoutProject"
        @keydown.enter.prevent="toggleIncludeWithoutProject"
        @keydown.space.prevent="toggleIncludeWithoutProject"
      >
        <v-icon icon="mdi-folder-off-outline" size="18" />
        <span class="include-toggle-label">{{ t('reports.filters.includeWithoutProject') }}</span>
        <span class="track"><span class="thumb"></span></span>
      </div>
    </div>
  </v-card>
</template>

<style scoped>
.filter-panel { background: var(--code-bg) !important; border-color: var(--border) !important; display: block; }
.filter-panel :deep(.v-field) { background-color: var(--card-bg) !important; border-radius: 8px; color: var(--text-h); font-size: 0.9rem; }
.filter-panel :deep(.v-field__outline) { --v-field-border-opacity: 0.2; }
.multiselect { width: 210px; max-width: 230px; flex: 1 1 auto; }
.multiselect-expanded { width: 270px; max-width: 270px; flex-basis: 270px; }
.color-dot { width: 8px; height: 8px; border-radius: 50%; display: inline-block; }

/* Переключатель в стиле полей фильтра: та же высота, обводка и фон */
.include-toggle {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 12px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--card-bg);
  color: var(--text-h);
  font-size: 0.9rem;
  white-space: nowrap;
  cursor: pointer;
  user-select: none;
  transition: border-color 0.15s;
}
.include-toggle:hover { border-color: rgba(255, 255, 255, 0.3); }
.include-toggle:focus-visible { outline: 2px solid var(--accent); outline-offset: 2px; }
.include-toggle.is-on { border-color: var(--accent); }
.include-toggle.is-disabled { opacity: 0.45; cursor: not-allowed; }
.include-toggle .track {
  position: relative;
  width: 32px;
  height: 18px;
  border-radius: 9px;
  background: var(--border);
  transition: background 0.15s;
}
.include-toggle.is-on .track { background: var(--accent); }
.include-toggle .thumb {
  position: absolute;
  top: 2px;
  left: 2px;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: #fff;
  transition: transform 0.15s;
}
.include-toggle.is-on .thumb { transform: translateX(14px); }
</style>
