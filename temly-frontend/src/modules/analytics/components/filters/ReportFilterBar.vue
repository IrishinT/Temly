<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { buildDisplayNames } from '@/common/utils/displayNames'
import { getVuetifyRaw, type SelectOption } from '@/common/utils/vuetifyItems'

import type { ReportFilterState } from '../../types'
import type { ClientResponse, ProjectResponse } from '@/modules/projects/types'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'
import type { TagResponse } from '@/modules/tags/types'

import TagSelector from '@/modules/tags/components/TagSelector.vue'
import DateRangePresetPicker from '../DateRangePresetPicker.vue'
import FormControls from '@/common/components/FormControls.vue'
import BaseButton from '@/common/components/BaseButton.vue'

const props = defineProps<{
  filters: ReportFilterState
  options?: { clients: ClientResponse[]; projects: ProjectResponse[]; members: WorkspaceMemberResponse[]; tags: TagResponse[] }
  resetRange?: Pick<ReportFilterState, 'from' | 'to'>
}>()
const emit = defineEmits<{ (e: 'update:filters', value: ReportFilterState): void }>()
const getEntityColor = useEntityColor()
const menuProps = { contentClass: 'selection-menu selection-menu--report ui-type-menu' }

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
const hasActiveFilters = computed(() => {
  const { clientIds, projectIds, tagIds, userIds, includeWithoutProject, searchQuery, from, to } = props.filters
  const hasSelection = clientIds.length || projectIds.length || tagIds.length || userIds.length
  if (hasSelection || !includeWithoutProject) return true
  return Boolean(props.resetRange && (searchQuery.trim() || from !== props.resetRange.from || to !== props.resetRange.to))
})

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
  patch({
    clientIds: [], projectIds: [], tagIds: [], userIds: [], includeWithoutProject: true,
    ...(props.resetRange ? { ...props.resetRange, searchQuery: '' } : {})
  })
}

function getRaw(item: unknown): SelectOption {
  return getVuetifyRaw<SelectOption | undefined>(item) ?? {}
}

// Записи без проекта не учитываются при фильтре по клиенту или проекту, поэтому переключатель блокируем
const includeSwitchDisabled = computed(
  () => props.filters.clientIds.length > 0 || props.filters.projectIds.length > 0
)
</script>

<template>
  <FormControls fill="light" typography="control" menu-typography="menu">
    <v-card class="filter-panel pa-4 rounded-xl border d-flex flex-column ga-3" elevation="0">
      <div class="d-flex align-center justify-space-between ga-3">
        <DateRangePresetPicker
          :from="filters.from"
          :to="filters.to"
          @update:from="patch({ from: $event })"
          @update:to="patch({ to: $event })"
        />

        <v-tooltip :text="t('reports.filters.reset')">
          <template #activator="{ props: tooltipProps }">
            <span v-bind="tooltipProps" class="d-inline-flex">
              <BaseButton
                kind="ghost"
                size="small"
                icon="mdi-filter-remove-outline"
                :aria-label="t('reports.filters.reset')"
                :disabled="!hasActiveFilters"
                @click="resetFilters"
              />
            </span>
          </template>
        </v-tooltip>
      </div>

      <!-- Селекторы Клиентов, Проектов, Тегов и Пользователей -->
      <div class="filter-groups" :class="{ 'without-members': !canFilterUsers }">
        <div class="filter-client">
          <v-select
            :model-value="filters.clientIds"
            @update:model-value="patch({ clientIds: $event })"
            :items="clientOptions"
            item-title="name"
            item-value="id"
            :menu-props="menuProps"
            hide-details
            multiple
            clearable
            :placeholder="t('reports.filters.allClients')"
            prepend-inner-icon="mdi-domain"
          >
            <template #selection="{ item, index }">
              <span v-if="index === 0" class="selection-summary">
                <span class="selection-name" :style="{ color: getEntityColor(getRaw(item).color) }">{{ getRaw(item).name }}</span>
                <span v-if="filters.clientIds.length > 1" class="selection-count ui-type-work-body">(+{{ filters.clientIds.length - 1 }})</span>
              </span>
            </template>
            <template #item="{ props: itemProps, item }">
              <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
                <v-divider class="mb-2 opacity-20" />
                <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis ui-type-work-body">{{ getRaw(item).name }}</span>
              </div>
              <v-list-item v-else v-bind="itemProps" :title="''">
                <div class="d-flex align-center ga-2">
                  <span class="color-dot" :style="{ backgroundColor: getEntityColor(getRaw(item).color) }"></span>
                  <span>{{ getRaw(item).name }}</span>
                </div>
              </v-list-item>
            </template>
          </v-select>
        </div>

        <div class="filter-project">
          <v-select
            :model-value="filters.projectIds"
            @update:model-value="patch({ projectIds: $event })"
            :items="projectOptions"
            item-title="name"
            item-value="id"
            :menu-props="menuProps"
            hide-details
            multiple
            clearable
            :placeholder="t('reports.filters.allProjects')"
            prepend-inner-icon="mdi-folder-outline"
          >
            <template #selection="{ item, index }">
              <span v-if="index === 0" class="selection-summary">
                <span class="selection-name">{{ getRaw(item).name }}</span>
                <span v-if="filters.projectIds.length > 1" class="selection-count ui-type-work-body">(+{{ filters.projectIds.length - 1 }})</span>
              </span>
            </template>
            <template #item="{ props: itemProps, item }">
              <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
                <v-divider class="mb-2 opacity-20" />
                <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis ui-type-work-body">{{ getRaw(item).name }}</span>
              </div>
              <v-list-item v-else v-bind="itemProps" :title="''">
                <div class="d-flex align-center ga-2">
                  <span class="color-dot" :style="{ backgroundColor: getEntityColor(getRaw(item).clientColor) }"></span>
                  <span>{{ getRaw(item).name }}</span>
                </div>
              </v-list-item>
            </template>
          </v-select>
        </div>

        <div class="filter-tag">
          <TagSelector
            :tags="props.options?.tags"
            :model-value="filters.tagIds"
            @update:model-value="patch({ tagIds: $event })"
            density="compact"
            :placeholder="t('tags.allTags')"
            :allow-create="false"
            :hide-search="true"
            menu-class="selection-menu--report ui-type-control"
            class="ui-type-control"
          />
        </div>

        <div v-if="canFilterUsers" class="filter-member">
          <v-select
            :model-value="filters.userIds"
            @update:model-value="patch({ userIds: $event })"
            :items="memberItems"
            item-title="title"
            item-value="userId"
            :menu-props="menuProps"
            hide-details
            multiple
            clearable
            :placeholder="t('reports.filters.allMembers')"
            prepend-inner-icon="mdi-account-group-outline"
          >
            <template #selection="{ item, index }">
              <span v-if="index === 0" class="selection-summary">
                <span class="selection-name">{{ item.title }}</span>
                <span v-if="filters.userIds.length > 1" class="selection-count ui-type-work-body">(+{{ filters.userIds.length - 1 }})</span>
              </span>
            </template>
          </v-select>
        </div>

        <!-- Записи без проекта учитываются только без фильтра по клиенту и проекту: при фильтре они отсекаются -->
        <v-switch
          class="include-project"
          :model-value="filters.includeWithoutProject"
          :disabled="includeSwitchDisabled"
          :title="includeSwitchDisabled ? t('reports.filters.includeWithoutProjectHint') : undefined"
          density="compact"
          hide-details
          @update:model-value="patch({ includeWithoutProject: Boolean($event) })"
        >
          <template #label>
            <v-icon icon="mdi-folder-off-outline" size="18" class="mr-2" />
            {{ t('reports.filters.includeWithoutProject') }}
          </template>
        </v-switch>
      </div>
    </v-card>
  </FormControls>
</template>

<style scoped>
.filter-groups {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--space-3);
}
.filter-client, .filter-project { grid-column: span 3; }
.filter-tag, .filter-member, .include-project { grid-column: span 2; }
.without-members .filter-tag { grid-column: span 4; }
.include-project {
  background: var(--field-fill);
  border: 1px solid var(--control-border);
  border-radius: var(--radius-control);
  padding-inline: var(--space-3);
  height: var(--list-row-height);
  justify-self: start;
  max-width: 100%;
}
.include-project:has(input:checked):not(.v-input--disabled) { border-color: var(--primary); }
.include-project:deep(.v-selection-control) { flex-direction: row-reverse; gap: var(--space-2); min-height: 0; }
.include-project:deep(.v-label) { padding-inline-start: 0; font-size: inherit; opacity: 1; }
.filter-panel :deep(.v-select__selection) { min-width: 0; max-width: 100%; }
.filter-panel :deep(.v-field__input) { flex-wrap: nowrap; overflow: hidden; }
.selection-summary { display: flex; min-width: 0; gap: var(--space-1); white-space: nowrap; }
.selection-name { overflow: hidden; text-overflow: ellipsis; }
.selection-count { color: var(--text-secondary); }
.color-dot { width: var(--space-2); height: var(--space-2); border-radius: 50%; flex-shrink: 0; }
</style>
