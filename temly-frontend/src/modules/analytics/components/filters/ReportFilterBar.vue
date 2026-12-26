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
import UiKitButton from '@/common/components/UiKitButton.vue'

const props = defineProps<{
  filters: ReportFilterState
  options?: { clients: ClientResponse[]; projects: ProjectResponse[]; members: WorkspaceMemberResponse[]; tags: TagResponse[] }
  uiKitDemo?: boolean
}>()
const emit = defineEmits<{ (e: 'update:filters', value: ReportFilterState): void }>()
const getEntityColor = useEntityColor()
const initialDemoRange = { from: props.filters.from, to: props.filters.to }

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
  props.filters.clientIds.length > 0 || props.filters.projectIds.length > 0 || props.filters.tagIds.length > 0 || props.filters.userIds.length > 0 || !props.filters.includeWithoutProject ||
  (props.uiKitDemo && !!props.filters.searchQuery.trim()) ||
  (props.uiKitDemo && (props.filters.from !== initialDemoRange.from || props.filters.to !== initialDemoRange.to))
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
  patch({
    clientIds: [], projectIds: [], tagIds: [], userIds: [], includeWithoutProject: true,
    ...(props.uiKitDemo ? { ...initialDemoRange, searchQuery: '' } : {})
  })
}

function getRaw(item: unknown): SelectOption {
  return getVuetifyRaw<SelectOption | undefined>(item) ?? {}
}

// Записи без проекта не учитываются при фильтре по клиенту или проекту, поэтому переключатель блокируем
const includeSwitchDisabled = computed(
  () => props.filters.clientIds.length > 0 || props.filters.projectIds.length > 0
)

function toggleIncludeWithoutProject(event?: MouseEvent) {
  if (includeSwitchDisabled.value) return
  if (event?.target instanceof Element && event.target.closest('.ui-kit-report-include-project-switch')) return
  patch({ includeWithoutProject: !props.filters.includeWithoutProject })
}
</script>

<template>
  <v-card :class="['filter-panel pa-4 rounded-xl border d-flex flex-column ga-3', props.uiKitDemo && 'ui-kit-report-filter-bar']" elevation="0">
    <div :class="['d-flex align-center flex-wrap ga-3 mb-3', props.uiKitDemo && 'ui-kit-report-filter-top-row']">
      <DateRangePresetPicker
        :from="filters.from"
        :to="filters.to"
        :ui-kit-demo="props.uiKitDemo"
        @update:from="patch({ from: $event })"
        @update:to="patch({ to: $event })"
      />

      <v-spacer v-if="!props.uiKitDemo"></v-spacer>

      <v-tooltip v-if="props.uiKitDemo" class="ui-kit-report-filter-reset" :text="t('reports.filters.reset')">
        <template #activator="{ props: tooltipProps }">
          <span v-bind="tooltipProps" class="d-inline-flex ui-kit-report-filter-reset">
            <UiKitButton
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
      <v-btn
        v-else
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
    <div :class="['d-flex align-center flex-wrap ga-3', props.uiKitDemo && 'ui-kit-report-filter-groups', props.uiKitDemo && !canFilterUsers && 'ui-kit-report-filter-groups--without-members']">
      <div class="multiselect ui-kit-report-filter-client">
        <v-select
          :model-value="filters.clientIds"
          @update:model-value="patch({ clientIds: $event })"
          :items="clientOptions"
          item-title="name"
          item-value="id"
          density="compact"
          variant="outlined"
          :menu-props="props.uiKitDemo ? { contentClass: 'ui-kit-selection-menu ui-kit-report-selection-menu ui-type-menu' } : undefined"
          hide-details
          multiple
          clearable
          :placeholder="t('reports.filters.allClients')"
          prepend-inner-icon="mdi-domain"
        >
          <template #selection="{ item, index }">
            <span v-if="props.uiKitDemo && index === 0" class="ui-kit-report-selection-summary">
              <span class="ui-kit-report-selection-name" :style="{ color: getEntityColor(getRaw(item).color) }">{{ getRaw(item).name }}</span>
              <span v-if="filters.clientIds.length > 1" class="ui-kit-report-selection-count ui-type-work-body">(+{{ filters.clientIds.length - 1 }})</span>
            </span>
            <template v-else-if="!props.uiKitDemo">
              <span v-if="index === 0" class="text-truncate" style="max-width: 140px;" :style="{ color: getEntityColor(getRaw(item).color) }">{{ getRaw(item).name }}</span>
              <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.clientIds.length - 1 }})</span>
            </template>
          </template>
          <template #item="{ props: itemProps, item }">
            <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
              <v-divider class="mb-2 opacity-20" />
              <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis" :class="props.uiKitDemo && 'ui-type-work-body'">{{ getRaw(item).name }}</span>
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

      <div class="multiselect multiselect-expanded ui-kit-report-filter-project">
        <v-select
          :model-value="filters.projectIds"
          @update:model-value="patch({ projectIds: $event })"
          :items="projectOptions"
          item-title="name"
          item-value="id"
          density="compact"
          variant="outlined"
          :menu-props="props.uiKitDemo ? { contentClass: 'ui-kit-selection-menu ui-kit-report-selection-menu ui-type-menu' } : undefined"
          hide-details
          multiple
          clearable
          :placeholder="t('reports.filters.allProjects')"
          prepend-inner-icon="mdi-folder-outline"
        >
          <template #selection="{ item, index }">
            <span v-if="props.uiKitDemo && index === 0" class="ui-kit-report-selection-summary">
              <span class="ui-kit-report-selection-name">{{ getRaw(item).name }}</span>
              <span v-if="filters.projectIds.length > 1" class="ui-kit-report-selection-count ui-type-work-body">(+{{ filters.projectIds.length - 1 }})</span>
            </span>
            <template v-else-if="!props.uiKitDemo">
              <span v-if="index === 0" class="text-truncate" style="max-width: 180px;">{{ getRaw(item).name }}</span>
              <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.projectIds.length - 1 }})</span>
            </template>
          </template>
          <template #item="{ props: itemProps, item }">
            <div v-if="getRaw(item).isHeader" class="px-3 pt-2 pb-1" style="pointer-events: none;">
              <v-divider class="mb-2 opacity-20" />
              <span class="text-caption font-weight-bold text-uppercase text-medium-emphasis" :class="props.uiKitDemo && 'ui-type-work-body'">{{ getRaw(item).name }}</span>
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

      <div class="multiselect ui-kit-report-filter-tag">
        <TagSelector
          :tags="props.options?.tags"
          :model-value="filters.tagIds"
          @update:model-value="patch({ tagIds: $event })"
          density="compact"
          :placeholder="t('tags.allTags')"
          :allow-create="false"
          :hide-search="true"
          :ui-kit-demo="props.uiKitDemo"
          :class="props.uiKitDemo && 'ui-type-control'"
        />
      </div>

      <div v-if="canFilterUsers" class="multiselect multiselect-expanded ui-kit-report-filter-member">
        <v-select
          :model-value="filters.userIds"
          @update:model-value="patch({ userIds: $event })"
          :items="memberItems"
          item-title="title"
          item-value="userId"
          density="compact"
          variant="outlined"
          :menu-props="props.uiKitDemo ? { contentClass: 'ui-kit-selection-menu ui-kit-report-selection-menu ui-type-menu' } : undefined"
          hide-details
          multiple
          clearable
          :placeholder="t('reports.filters.allMembers')"
          prepend-inner-icon="mdi-account-group-outline"
        >
          <template #selection="{ item, index }">
            <span v-if="props.uiKitDemo && index === 0" class="ui-kit-report-selection-summary">
              <span class="ui-kit-report-selection-name">{{ item.title }}</span>
              <span v-if="filters.userIds.length > 1" class="ui-kit-report-selection-count ui-type-work-body">(+{{ filters.userIds.length - 1 }})</span>
            </span>
            <template v-else-if="!props.uiKitDemo">
              <span v-if="index === 0" class="text-truncate" style="max-width: 180px;">{{ item.title }}</span>
              <span v-if="index === 1" class="text-caption ml-1 text-medium-emphasis">(+{{ filters.userIds.length - 1 }})</span>
            </template>
          </template>
        </v-select>
      </div>

      <!-- Записи без проекта учитываются только без фильтра по клиенту и проекту: при фильтре они отсекаются -->
      <div
        v-if="props.uiKitDemo"
        class="ui-kit-choice-control ui-kit-report-include-project"
        :class="{ 'is-on': filters.includeWithoutProject, 'is-disabled': includeSwitchDisabled }"
        :title="includeSwitchDisabled ? t('reports.filters.includeWithoutProjectHint') : undefined"
        @click="toggleIncludeWithoutProject"
      >
        <v-icon icon="mdi-folder-off-outline" size="18" />
        <span>{{ t('reports.filters.includeWithoutProject') }}</span>
        <v-switch
          class="ui-kit-report-include-project-switch"
          :aria-label="t('reports.filters.includeWithoutProject')"
          :model-value="filters.includeWithoutProject"
          :disabled="includeSwitchDisabled"
          density="compact"
          hide-details
          @update:model-value="patch({ includeWithoutProject: Boolean($event) })"
        />
      </div>
      <div
        v-else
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
.filter-panel { background: var(--ui-kit-surface) !important; border-color: var(--ui-kit-border) !important; display: block; }
.filter-panel:not(.ui-kit-report-filter-bar) :deep(.v-field) { background-color: var(--ui-kit-surface) !important; border-radius: 8px; color: var(--ui-kit-text-primary); font-size: 0.9rem; }
.filter-panel:not(.ui-kit-report-filter-bar) :deep(.v-field__outline) { --v-field-border-opacity: 0.2; }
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
  border: 1px solid var(--ui-kit-border);
  border-radius: 8px;
  background: var(--ui-kit-surface);
  color: var(--ui-kit-text-primary);
  font-size: 0.9rem;
  white-space: nowrap;
  cursor: pointer;
  user-select: none;
  transition: border-color 0.15s;
}
.include-toggle:hover { border-color: rgba(255, 255, 255, 0.3); }
.include-toggle:focus-visible { outline: 2px solid var(--ui-kit-primary); outline-offset: 2px; }
.include-toggle.is-on { border-color: var(--ui-kit-primary); }
.include-toggle.is-disabled { opacity: 0.45; cursor: not-allowed; }
.include-toggle .track {
  position: relative;
  width: 32px;
  height: 18px;
  border-radius: 9px;
  background: var(--ui-kit-border);
  transition: background 0.15s;
}
.include-toggle.is-on .track { background: var(--ui-kit-primary); }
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
