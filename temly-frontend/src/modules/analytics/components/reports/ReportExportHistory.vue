<script setup lang="ts">
import { computed, ref, useId, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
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
  uiKitDemo?: boolean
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
    <h3 class="text-h6 font-weight-bold mb-3">{{ t('reports.exportHistory.title') }}</h3>

    <LoadingIndicator v-if="isLoading && props.uiKitDemo" />
    <v-skeleton-loader v-else-if="isLoading" class="border rounded-xl" type="table-heading, table-row@3" />
    <v-alert
      v-else-if="isError"
      type="warning"
      variant="tonal"
      :text="t('reports.exportHistory.loadError')"
    >
      <template #append>
        <v-btn variant="text" class="text-none" @click="emit('retry')">
          {{ t('reports.exportHistory.retry') }}
        </v-btn>
      </template>
    </v-alert>
    <EmptyState
      v-else-if="rows.length === 0"
      icon="mdi-microsoft-excel"
      :title="t('reports.exportHistory.empty')"
    />

    <v-table
      v-else
      class="border rounded-xl"
      density="comfortable"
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
          <td class="export-period py-3">
            <div v-if="snapshot" class="d-flex align-center ga-2 font-weight-medium">
              <v-icon icon="mdi-calendar-range-outline" size="18" class="text-medium-emphasis" />
              <span>{{ snapshot.period }}</span>
            </div>
            <span v-else class="text-medium-emphasis">
              <span aria-hidden="true">—</span>
              <span class="d-sr-only">{{ t('reports.exportHistory.noPeriod') }}</span>
            </span>
          </td>
          <td class="export-filters py-3">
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
                <UiKitButton
                  v-bind="tooltipProps"
                  kind="secondary"
                  prepend-icon="mdi-download-outline"
                  :aria-label="t('reports.exportHistory.downloadCreatedAt', { date: createdAt })"
                  :loading="downloadingId === item.id"
                  :disabled="downloadingId !== null && downloadingId !== item.id"
                  @click="emit('download', item)"
                >
                  {{ t('reports.exportHistory.download') }}
                </UiKitButton>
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
      <UiKitDialogFrame :ui-kit="props.uiKitDemo" variant="form" class="export-filter-dialog" rounded="0">
        <div class="d-flex align-start justify-space-between ga-3 px-5 pt-4 pb-3">
          <div>
            <h4 :id="filterTitleId" class="text-h6 font-weight-bold">{{ t('reports.exportHistory.filterTitle') }}</h4>
            <div class="text-body-2 text-medium-emphasis mt-1">{{ activeSnapshot?.period }}</div>
          </div>
          <v-btn
            icon="mdi-close"
            variant="text"
            size="small"
            :aria-label="t('reports.exportHistory.closeFilters')"
            @click="filtersOpen = false"
          />
        </div>
        <v-card-text class="px-5 pt-2">
          <v-text-field
            v-model="search"
            prepend-inner-icon="mdi-magnify"
            density="compact"
            variant="outlined"
            clearable
            hide-details
            class="mb-4"
            :placeholder="t('reports.exportHistory.searchFilters')"
            :aria-label="t('reports.exportHistory.searchFilters')"
          />
          <v-expansion-panels v-if="matchingGroups.length" v-model="expandedGroups" multiple variant="accordion">
            <v-expansion-panel v-for="group in matchingGroups" :key="group.key" :value="group.key">
              <v-expansion-panel-title static>
                <span class="filter-group-heading" :style="{ '--export-filter-color': group.color }">
                  <v-icon :icon="group.icon" size="18" class="filter-group-icon" />
                  <span class="font-weight-medium">{{ group.label }}</span>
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
        </v-card-text>
      </UiKitDialogFrame>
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
.filter-group-values { list-style: none; max-height: 15rem; overflow: auto; overflow-wrap: anywhere; }
.filter-group-values li + li { border-top: 1px solid rgba(var(--v-border-color), var(--v-border-opacity)); }
:global(.v-dialog > .export-filter-dialog-content) { height: 100%; margin: 0; }
</style>
