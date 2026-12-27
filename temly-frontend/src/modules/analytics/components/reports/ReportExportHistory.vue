<script setup lang="ts">
import { computed, ref, useId, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'
import { useEntityColor } from '@/common/composables/useEntityColor'
import type { ClientResponse, ProjectResponse } from '@/modules/projects/types'
import type { TagResponse } from '@/modules/tags/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { ReportExportFilterSnapshot, ReportExportHistoryItem } from '../../types'

const props = defineProps<{
  items: ReportExportHistoryItem[]
  isLoading: boolean
  isError: boolean
  downloadingId: number | null
  options?: { clients: ClientResponse[]; projects: ProjectResponse[]; tags: TagResponse[] }
}>()
const emit = defineEmits<{
  (e: 'retry'): void
  (e: 'download', item: ReportExportHistoryItem): void
}>()

const { t, locale } = useI18n()
const getEntityColor = useEntityColor()
const workspaceStore = useWorkspaceStore()
const filterTitleId = useId()
const filterTrigger = ref<HTMLElement>()
const filtersOpen = ref(false)
const activeExportId = ref<number>()
const search = ref<string | null>('')
const expandedGroups = ref<string[]>([])
const dateTimeFormatter = computed(() => new Intl.DateTimeFormat(locale.value, {
  dateStyle: 'medium',
  timeStyle: 'short'
}))
const inlineFilterLimit = 4
const { data: clients } = useQuery({
  queryKey: ['clients', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<ClientResponse[]>('/clients?includeArchived=true')).data,
  enabled: computed(() => !props.options && !!workspaceStore.activeWorkspaceId && props.items.some(item => item.filterSnapshot?.clients.length))
})
const { data: projects } = useQuery({
  queryKey: ['projects', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<ProjectResponse[]>('/projects?includeArchived=true')).data,
  enabled: computed(() => !props.options && !!workspaceStore.activeWorkspaceId && props.items.some(item => item.filterSnapshot?.projects.length))
})
const { data: tags } = useQuery({
  queryKey: ['tags', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<TagResponse[]>('/tags')).data,
  enabled: computed(() => !props.options && !!workspaceStore.activeWorkspaceId && props.items.some(item => item.filterSnapshot?.tags.length))
})
const clientColors = computed(() => new Map((props.options?.clients ?? clients.value)?.map(client => [client.id, client.color])))
const projectColors = computed(() => new Map((props.options?.projects ?? projects.value)?.map(project => [project.id, project.clientColor])))
const tagColors = computed(() => new Map((props.options?.tags ?? tags.value)?.map(tag => [tag.id, tag.color])))

interface FilterItem {
  key: string
  icon: string
  text: string
  color?: string
}

interface FilterGroup {
  key: string
  icon: string
  label: string
  color?: string
  items: FilterItem[]
}

function describeSnapshot(snapshot: ReportExportFilterSnapshot) {
  const selections = [
    { key: 'clients', icon: 'mdi-domain', label: t('reports.export.clientsGroup'), items: snapshot.clients, colors: clientColors.value, accent: 'COLOR_11' },
    { key: 'projects', icon: 'mdi-folder-outline', label: t('reports.export.projectsGroup'), items: snapshot.projects, colors: projectColors.value, accent: 'COLOR_09' },
    { key: 'tags', icon: 'mdi-tag-outline', label: t('reports.export.tagsGroup'), items: snapshot.tags, colors: tagColors.value, accent: 'COLOR_14' },
    { key: 'members', icon: 'mdi-account-outline', label: t('reports.export.membersGroup'), items: snapshot.users, colors: undefined, accent: undefined }
  ] as const
  const groups: FilterGroup[] = selections.filter(group => group.items.length > 0).map(({ key, icon, label, items, colors, accent }) => ({
    key, icon, label,
    color: accent ? getEntityColor(accent) : undefined,
    items: items.map(({ id, name }): FilterItem => {
      const color = colors?.get(id)
      return { key: `${key}-${id}`, icon, text: name || `#${id}`, color: color ? getEntityColor(color) : undefined }
    })
  }))
  const otherFilters: FilterItem[] = []
  if (snapshot.searchQuery) {
    otherFilters.push({
      key: 'search',
      icon: 'mdi-magnify',
      text: snapshot.searchQuery
    })
  }
  if (!snapshot.includeWithoutProject) {
    otherFilters.push({ key: 'with-project', icon: 'mdi-folder-check-outline', text: t('reports.export.withProjectOnly') })
  }
  if (otherFilters.length) {
    groups.push({ key: 'other', icon: 'mdi-filter-variant', label: t('reports.export.otherFilters'), items: otherFilters })
  }

  const periodFormatter = new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium', timeZone: snapshot.timeZone })
  return {
    period: periodFormatter.formatRange(new Date(snapshot.from), new Date(snapshot.to)),
    groups,
    filters: groups.flatMap(group => group.items)
  }
}

const rows = computed(() => props.items.map(item => ({
  item,
  snapshot: item.filterSnapshot ? describeSnapshot(item.filterSnapshot) : null,
  createdAt: dateTimeFormatter.value.format(new Date(item.createdAt))
})))
const activeSnapshot = computed(() => rows.value.find(row => row.item.id === activeExportId.value)?.snapshot)
const normalizedSearch = computed(() => search.value?.trim().toLocaleLowerCase(locale.value) || '')
const matchingGroups = computed(() => (activeSnapshot.value?.groups ?? [])
  .map(group => ({
    ...group,
    items: group.items.filter(item => item.text.toLocaleLowerCase(locale.value).includes(normalizedSearch.value))
  }))
  .filter(group => group.items.length > 0))

function openFilters(id: number, event: MouseEvent) {
  activeExportId.value = id
  filterTrigger.value = event.currentTarget as HTMLElement
  search.value = ''
  expandedGroups.value = matchingGroups.value.slice(0, 1).map(group => group.key)
  filtersOpen.value = true
}

watch(normalizedSearch, query => {
  expandedGroups.value = (query ? matchingGroups.value : matchingGroups.value.slice(0, 1)).map(group => group.key)
})
</script>

<template>
  <div>
    <h3 class="ui-type-section-heading mb-3">{{ t('reports.exportHistory.title') }}</h3>

    <LoadingIndicator v-if="isLoading" />
    <EmptyState v-else-if="isError" icon="mdi-alert-circle-outline" :title="t('reports.exportHistory.loadError')">
      <template #actions>
        <BaseButton kind="outlined" prepend-icon="mdi-refresh" @click="emit('retry')">
          {{ t('reports.exportHistory.retry') }}
        </BaseButton>
      </template>
    </EmptyState>
    <EmptyState
      v-else-if="rows.length === 0" size="section"
      icon="mdi-microsoft-excel"
      :title="t('reports.exportHistory.empty')"
    />

    <v-table
      v-else
      class="border rounded-xl ui-type-work-body"
      density="compact"
    >
      <thead>
        <tr>
          <th scope="col">{{ t('reports.export.period') }}</th>
          <th scope="col">{{ t('reports.exportHistory.filters') }}</th>
          <th scope="col">{{ t('reports.exportHistory.author') }}</th>
          <th scope="col">{{ t('reports.exportHistory.createdAt') }}</th>
          <th scope="col"><span class="d-sr-only">{{ t('reports.exportHistory.download') }}</span></th>
        </tr>
      </thead>
      <tbody>
        <tr
          v-for="{ item, snapshot, createdAt } in rows"
          :key="item.id"
          :class="{ 'export-row-active': filtersOpen && activeExportId === item.id }"
        >
          <td class="export-period py-2">
            <div v-if="snapshot" class="d-flex align-center ga-2 font-weight-medium">
              <v-icon icon="mdi-calendar-range-outline" size="18" class="text-medium-emphasis" />
              <span>{{ snapshot.period }}</span>
            </div>
            <span v-else class="text-medium-emphasis">
              <span aria-hidden="true">—</span>
              <span class="d-sr-only">{{ t('reports.exportHistory.noPeriod') }}</span>
            </span>
          </td>
          <td class="export-filters py-2">
            <div v-if="snapshot && snapshot.filters.length > inlineFilterLimit" class="d-flex align-center flex-wrap ga-1">
              <span
                v-for="group in snapshot.groups"
                :key="group.key"
                class="filter-label filter-count"
                :style="{ '--export-filter-color': group.color }"
                :title="t('reports.exportHistory.groupCount', { group: group.label, count: group.items.length })"
              >
                <v-icon :icon="group.icon" size="15" />
                <span aria-hidden="true">{{ group.items.length }}</span>
                <span class="d-sr-only">{{ t('reports.exportHistory.groupCount', { group: group.label, count: group.items.length }) }}</span>
              </span>
              <v-btn
                variant="outlined"
                size="small"
                :height="30"
                class="filter-trigger text-none"
                append-icon="mdi-chevron-right"
                aria-haspopup="dialog"
                :aria-expanded="filtersOpen && activeExportId === item.id"
                @click="openFilters(item.id, $event)"
              >
                {{ t('reports.exportHistory.allFilters', { count: snapshot.filters.length }) }}
              </v-btn>
            </div>
            <div v-else-if="snapshot?.filters.length" class="d-flex flex-wrap ga-1">
              <span
                v-for="filter in snapshot.filters"
                :key="filter.key"
                class="filter-label"
                :style="{ '--export-filter-color': filter.color }"
              >
                <v-icon :icon="filter.icon" size="15" />
                <span>{{ filter.text }}</span>
              </span>
            </div>
            <span v-else-if="snapshot" class="filter-label">
              <v-icon icon="mdi-format-list-bulleted" size="15" />
              <span>{{ t('reports.exportHistory.allEntries') }}</span>
            </span>
            <span v-else class="text-medium-emphasis">
              {{ t('reports.exportHistory.noSnapshot') }}
            </span>
          </td>
          <td>{{ item.createdByName || t('reports.exportHistory.unknownAuthor') }}</td>
          <td class="text-no-wrap"><time :datetime="item.createdAt">{{ createdAt }}</time></td>
          <td class="text-end">
            <v-tooltip :text="t('reports.exportHistory.download')">
              <template #activator="{ props: tooltipProps }">
                <BaseButton
                  v-bind="tooltipProps"
                  kind="ghost"
                  size="small"
                  prepend-icon="mdi-download-outline"
                  :aria-label="t('reports.exportHistory.downloadCreatedAt', { date: createdAt })"
                  :loading="downloadingId === item.id"
                  :disabled="downloadingId !== null && downloadingId !== item.id"
                  @click="emit('download', item)"
                >
                  {{ t('reports.exportHistory.download') }}
                </BaseButton>
              </template>
            </v-tooltip>
          </td>
        </tr>
      </tbody>
    </v-table>

    <v-dialog
      v-model="filtersOpen"
      :activator="filterTrigger"
      :open-on-click="false"
      width="440"
      max-width="100%"
      max-height="100%"
      class="justify-end"
      content-class="export-filter-dialog-content"
      :aria-labelledby="filterTitleId"
      scrollable
    >
      <DialogFrame variant="form" class="export-filter-dialog" header-class="export-filter-header" content-class="export-filter-content">
        <template #header>
          <div class="export-filter-heading">
            <h4 :id="filterTitleId">{{ t('reports.exportHistory.filterTitle') }}</h4>
            <v-tooltip :text="t('reports.exportHistory.closeFilters')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-close" :aria-label="t('reports.exportHistory.closeFilters')" @click="filtersOpen = false" /></template></v-tooltip>
          </div>
          <div class="export-filter-period">
            <v-icon icon="mdi-calendar-range-outline" size="17" />
            <span>{{ activeSnapshot?.period }}</span>
          </div>
        </template>
        <template #content>
          <v-text-field
            v-model="search"
            prepend-inner-icon="mdi-magnify"
            density="compact"
            variant="outlined"
            clearable
            hide-details
            class="export-filter-search form-field"
            :placeholder="t('reports.exportHistory.searchFilters')"
            :aria-label="t('reports.exportHistory.searchFilters')"
          />
          <v-expansion-panels v-if="matchingGroups.length" v-model="expandedGroups" multiple variant="accordion" class="export-filter-groups">
            <v-expansion-panel v-for="group in matchingGroups" :key="group.key" :value="group.key">
              <v-expansion-panel-title static>
                <span class="filter-group-heading" :style="{ '--export-filter-color': group.color }">
                  <v-icon :icon="group.icon" size="18" class="filter-group-icon" />
                  <span class="filter-group-title">{{ group.label }}</span>
                  <span class="filter-label filter-count filter-group-count">{{ group.items.length }}</span>
                </span>
              </v-expansion-panel-title>
              <v-expansion-panel-text>
                <ul class="filter-group-values">
                  <li
                    v-for="filter in group.items"
                    :key="filter.key"
                    class="d-flex align-center ga-2 py-2"
                    :style="{ '--export-filter-color': filter.color }"
                  >
                    <v-icon :icon="filter.icon" size="17" class="filter-group-icon" />
                    <span>{{ filter.text }}</span>
                  </li>
                </ul>
              </v-expansion-panel-text>
            </v-expansion-panel>
          </v-expansion-panels>
          <p v-else-if="normalizedSearch" class="text-medium-emphasis">{{ t('reports.exportHistory.noMatchingFilters') }}</p>
        </template>
      </DialogFrame>
    </v-dialog>
  </div>
</template>

<style scoped>
.export-period { min-width: 155px; }
.export-filters { width: 48%; min-width: 220px; overflow-wrap: anywhere; }
.export-row-active { background: rgba(var(--v-theme-primary), 0.08); }
.filter-group-heading,
.filter-group-values { --export-filter-color: rgba(var(--v-theme-on-surface), 0.60); }
.filter-label {
  --filter-accent: var(--export-filter-color, rgba(var(--v-theme-on-surface), 0.60));
  display: inline-flex;
  align-items: flex-start;
  gap: 5px;
  max-width: 100%;
  padding: 4px 8px;
  border: 1px solid color-mix(in srgb, var(--filter-accent) 25%, transparent);
  border-radius: 8px;
  background: color-mix(in srgb, var(--filter-accent) 11%, transparent);
  font-size: 0.8125rem;
  line-height: 1.25rem;
}
.filter-label .v-icon { color: var(--filter-accent); flex-shrink: 0; margin-top: 2px; }
.filter-group-icon { color: var(--export-filter-color); flex-shrink: 0; }
.filter-count { font-variant-numeric: tabular-nums; }
.filter-trigger {
  min-width: 0;
  padding-inline: 8px;
  border-color: rgba(var(--v-theme-on-surface), 0.20);
  border-radius: 8px;
  color: rgba(var(--v-theme-on-surface), 0.85);
  font-size: 0.8125rem;
  letter-spacing: normal;
}
.filter-trigger :deep(.v-btn__append) { margin-inline-start: 4px; }
.filter-group-heading {
  display: grid;
  flex: 1;
  grid-template-columns: 18px minmax(0, 1fr) 3rem;
  align-items: center;
  gap: 8px;
  min-width: 0;
  margin-inline-end: 12px;
}
.filter-group-count { justify-content: center; padding: 1px 4px; }
.filter-group-values { list-style: none; margin: 0; padding: 0 0 0 var(--space-3); color: var(--text-secondary); font-size: var(--type-secondary-size); line-height: 1.45; overflow-wrap: anywhere; }
.filter-group-title { color: var(--text-primary); font-weight: 600; }
.export-filter-dialog { height: 100%; }
.export-filter-header { padding: var(--space-4) var(--space-4) var(--space-2); }
.export-filter-content { padding: 0 var(--space-4) var(--space-4); }
.export-filter-heading { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); }
.export-filter-heading h4 { margin: 0; color: var(--text-primary); font-size: var(--type-section-size); font-weight: 600; }
.export-filter-period { display: flex; align-items: center; gap: var(--space-2); margin-top: var(--space-2); color: var(--text-secondary); font-size: var(--type-secondary-size); font-weight: 400; }
.export-filter-period .v-icon { color: var(--text-secondary); }
.export-filter-search { margin-bottom: var(--space-3); }
.export-filter-groups { background: transparent; }
.export-filter-groups :deep(.v-expansion-panel) { background: transparent; color: var(--text-primary); }
.export-filter-groups :deep(.v-expansion-panel-title) { min-height: 44px; padding-inline: var(--space-2); }
.export-filter-groups :deep(.v-expansion-panel-text__wrapper) { padding: 0 var(--space-2) var(--space-2); }
:global(.v-dialog > .export-filter-dialog-content) { height: 100%; margin: 0; }
</style>
