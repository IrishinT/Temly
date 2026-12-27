<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import dayjs from 'dayjs'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { buildDisplayNames } from '@/common/utils/displayNames'
import DialogActions from '@/common/components/DialogActions.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'
import FormControls from '@/common/components/FormControls.vue'
import type { ClientResponse, ProjectResponse } from '@/modules/projects/types'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'
import type { TagResponse } from '@/modules/tags/types'
import type { ReportColumn, ReportDurationFormatter, ReportExportSettings, ReportFilterState } from '../../types'

const props = defineProps<{
  modelValue: boolean
  filters: ReportFilterState
  isExporting: boolean
  options?: { clients: ClientResponse[]; projects: ProjectResponse[]; tags: TagResponse[]; members: WorkspaceMemberResponse[] }
}>()
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'export', settings: ReportExportSettings): void
}>()

const { t, locale } = useI18n()
const workspaceStore = useWorkspaceStore()
const filtersExpanded = ref(false)
const durationSampleSeconds = ref(0)
const settings = ref<ReportExportSettings>({
  includedColumns: ['DATE', 'USER', 'CLIENT', 'PROJECT', 'TAGS', 'DESCRIPTION', 'START_TIME', 'END_TIME', 'DURATION_TIME', 'DURATION_DEC'],
  durationFormatter: 'PADDED_HOURS_MINUTES_SECONDS'
})

const { data: clients } = useQuery({
  queryKey: ['clients', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<ClientResponse[]>('/clients?includeArchived=true')).data,
  enabled: computed(() => !props.options)
})
const { data: projects } = useQuery({
  queryKey: ['projects', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<ProjectResponse[]>('/projects?includeArchived=true')).data,
  enabled: computed(() => !props.options)
})
const { data: tags } = useQuery({
  queryKey: ['tags'],
  queryFn: async () => (await api.get<TagResponse[]>('/tags')).data,
  enabled: computed(() => !props.options)
})
const { data: members } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => (await api.get<WorkspaceMemberResponse[]>('/members')).data,
  enabled: computed(() => !props.options && workspaceStore.canViewTeamAnalytics)
})

const memberNames = computed(() => buildDisplayNames((props.options?.members ?? members.value ?? []).map(m => ({ userId: m.userId, userName: m.userName, email: m.email }))))
function selectedNames(ids: number[], items: Array<{ id: number; name: string }> | undefined) {
  return ids.map(id => items?.find(item => item.id === id)?.name || `#${id}`)
    .sort((a, b) => a.localeCompare(b, locale.value, { sensitivity: 'base' }))
}
const selectedClients = computed(() => selectedNames(props.filters.clientIds, props.options?.clients ?? clients.value))
const selectedProjects = computed(() => selectedNames(props.filters.projectIds, props.options?.projects ?? projects.value))
const selectedTags = computed(() => selectedNames(props.filters.tagIds, props.options?.tags ?? tags.value))
const selectedUsers = computed(() => props.filters.userIds.map(id => memberNames.value.get(id) || `#${id}`))
const basicColumnKeys: ReportColumn[] = ['DATE', 'USER', 'CLIENT', 'PROJECT', 'TAGS', 'DESCRIPTION']
const timeColumnKeys: ReportColumn[] = ['START_TIME', 'END_TIME', 'DURATION_TIME', 'DURATION_DEC']
const columnIcons: Record<ReportColumn, string> = {
  DATE: 'mdi-calendar-outline', USER: 'mdi-account-outline', CLIENT: 'mdi-domain', PROJECT: 'mdi-folder-outline',
  TAGS: 'mdi-tag-outline', DESCRIPTION: 'mdi-text-box-outline', START_TIME: 'mdi-play-circle-outline',
  END_TIME: 'mdi-stop-circle-outline', DURATION_TIME: 'mdi-timer-outline', DURATION_DEC: 'mdi-chart-timeline-variant'
}
const durationFormats: ReportDurationFormatter[] = ['HOURS_MINUTES', 'HOURS_MINUTES_SECONDS', 'PADDED_HOURS_MINUTES', 'PADDED_HOURS_MINUTES_SECONDS']
function formatDurationSample(format: ReportDurationFormatter, totalSeconds: number) {
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60
  const pad = (value: number) => String(value).padStart(2, '0')
  const formattedHours = format.startsWith('PADDED_') ? pad(hours) : String(hours)
  const formattedTime = `${formattedHours}:${pad(minutes)}`
  return format.endsWith('_SECONDS') ? `${formattedTime}:${pad(seconds)}` : formattedTime
}
const durationPreview = computed(() => formatDurationSample(settings.value.durationFormatter, durationSampleSeconds.value))
const durationOptions = computed(() => durationFormats.map(value => ({
  value,
  title: formatDurationSample(value, durationSampleSeconds.value)
})))
const canExport = computed(() => settings.value.includedColumns.length > 0 && !props.isExporting)
const hasSelectedFilters = computed(() =>
  selectedClients.value.length > 0 || selectedProjects.value.length > 0 || selectedTags.value.length > 0 || selectedUsers.value.length > 0 ||
  !!props.filters.searchQuery.trim() || !props.filters.includeWithoutProject
)
const selectedFilterCount = computed(() => selectedClients.value.length + selectedProjects.value.length + selectedTags.value.length +
  selectedUsers.value.length + (props.filters.searchQuery.trim() ? 1 : 0) + (!props.filters.includeWithoutProject ? 1 : 0))

watch(() => props.modelValue, (isOpen) => {
  if (!isOpen) return
  const now = new Date()
  durationSampleSeconds.value = now.getHours() * 3600 + now.getMinutes() * 60 + now.getSeconds()
}, { immediate: true })

function exportReport() {
  if (!canExport.value) return
  emit('export', { ...settings.value, includedColumns: [...settings.value.includedColumns] })
}

function toggleColumn(column: ReportColumn) {
  const included = settings.value.includedColumns
  settings.value.includedColumns = included.includes(column)
    ? included.filter(item => item !== column)
    : [...included, column]
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="660" scrollable @update:model-value="emit('update:modelValue', $event)">
    <DialogFrame variant="form" header-class="d-flex align-center ga-3 px-5 pt-4" content-class="px-5 pt-3 pb-5" actions-class="px-5 pb-4 pt-0">
      <template #header>
        <span class="title-icon"><v-icon icon="mdi-microsoft-excel" size="21" /></span>
        {{ t('reports.export.settingsTitle') }}
        <v-spacer />
        <v-tooltip :text="t('common.close')"><template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-close" :aria-label="t('common.close')" :disabled="isExporting" @click="emit('update:modelValue', false)" /></template></v-tooltip>
      </template>
      <template #content>
        <div class="d-flex flex-column ga-4">
          <section class="period-panel">
            <div class="period-heading">
              <v-icon icon="mdi-calendar-range" size="20" />
              <span>{{ t('reports.export.period') }}</span>
            </div>
            <strong class="period-range">{{ dayjs(filters.from).format('DD.MM.YYYY') }} – {{ dayjs(filters.to).format('DD.MM.YYYY') }}</strong>
          </section>

          <section class="filters-section">
            <button
              v-if="hasSelectedFilters"
              type="button"
              class="filter-toggle"
              :aria-expanded="filtersExpanded"
              @click="filtersExpanded = !filtersExpanded"
            >
              <v-icon icon="mdi-filter-check-outline" size="19" />
              <span>{{ t('reports.export.activeFilters') }}</span>
              <span class="filter-count">{{ selectedFilterCount }}</span>
              <span class="filter-spacer" />
              <v-icon :icon="filtersExpanded ? 'mdi-chevron-up' : 'mdi-chevron-down'" />
            </button>
            <p v-else class="no-filters">{{ t('reports.export.allEntries') }}</p>
            <div v-if="filtersExpanded && hasSelectedFilters" class="filter-groups">
              <section v-if="selectedClients.length" class="filter-group">
                <h4><v-icon icon="mdi-domain" />{{ t('reports.export.clientsGroup') }}</h4>
                <div class="filter-chips"><v-chip v-for="name in selectedClients" :key="`client-${name}`" size="small" variant="tonal">{{ name }}</v-chip></div>
              </section>
              <section v-if="selectedProjects.length" class="filter-group">
                <h4><v-icon icon="mdi-folder-outline" />{{ t('reports.export.projectsGroup') }}</h4>
                <div class="filter-chips"><v-chip v-for="name in selectedProjects" :key="`project-${name}`" size="small" variant="tonal">{{ name }}</v-chip></div>
              </section>
              <section v-if="selectedTags.length" class="filter-group">
                <h4><v-icon icon="mdi-tag-outline" />{{ t('reports.export.tagsGroup') }}</h4>
                <div class="filter-chips"><v-chip v-for="name in selectedTags" :key="`tag-${name}`" size="small" variant="tonal">{{ name }}</v-chip></div>
              </section>
              <section v-if="selectedUsers.length" class="filter-group">
                <h4><v-icon icon="mdi-account-group-outline" />{{ t('reports.export.membersGroup') }}</h4>
                <div class="filter-chips"><v-chip v-for="name in selectedUsers" :key="`user-${name}`" size="small" variant="tonal">{{ name }}</v-chip></div>
              </section>
              <section v-if="filters.searchQuery.trim() || !filters.includeWithoutProject" class="filter-group">
                <h4><v-icon icon="mdi-tune-variant" />{{ t('reports.export.otherFilters') }}</h4>
                <div class="filter-chips">
                  <v-chip v-if="filters.searchQuery.trim()" size="small" variant="tonal" prepend-icon="mdi-magnify">{{ filters.searchQuery.trim() }}</v-chip>
                  <v-chip v-if="!filters.includeWithoutProject" size="small" variant="tonal" prepend-icon="mdi-folder-off-outline">{{ t('reports.export.withProjectOnly') }}</v-chip>
                </div>
              </section>
            </div>
          </section>

          <section class="columns-section">
            <div class="columns-heading">
              <h3><v-icon icon="mdi-view-column-outline" />{{ t('reports.export.columns') }}</h3>
              <span>{{ t('reports.export.columnsHint') }}</span>
            </div>
            <div class="column-groups">
              <section class="column-group">
                <h4 class="column-group-title">{{ t('reports.export.basicFields') }}</h4>
                <div class="column-grid">
                  <button v-for="column in basicColumnKeys" :key="column" type="button" class="column-card" :class="{ 'is-selected': settings.includedColumns.includes(column) }" :aria-pressed="settings.includedColumns.includes(column)" @click="toggleColumn(column)">
                    <v-icon :icon="columnIcons[column]" size="19" />
                    <span>{{ t(`reports.export.column.${column}`) }}</span>
                    <span v-if="settings.includedColumns.includes(column)" class="column-order">{{ settings.includedColumns.indexOf(column) + 1 }}</span>
                    <v-icon v-else icon="mdi-circle-outline" size="17" class="column-check" />
                  </button>
                </div>
              </section>
              <section class="column-group">
                <h4 class="column-group-title">{{ t('reports.export.timeFields') }}</h4>
                <div class="column-grid">
                  <button v-for="column in timeColumnKeys" :key="column" type="button" class="column-card" :class="{ 'is-selected': settings.includedColumns.includes(column) }" :aria-pressed="settings.includedColumns.includes(column)" @click="toggleColumn(column)">
                    <v-icon :icon="columnIcons[column]" size="19" />
                    <span>{{ t(`reports.export.column.${column}`) }}</span>
                    <span v-if="settings.includedColumns.includes(column)" class="column-order">{{ settings.includedColumns.indexOf(column) + 1 }}</span>
                    <v-icon v-else icon="mdi-circle-outline" size="17" class="column-check" />
                  </button>
                </div>
              </section>
            </div>
          </section>

          <section class="duration-section">
            <div class="section-heading duration-heading">
              <h3><v-icon icon="mdi-timer-cog-outline" />{{ t('reports.export.durationFormatLabel') }}</h3>
            </div>
            <FormControls fill="light">
              <v-select
                v-model="settings.durationFormatter"
                :items="durationOptions"
                item-title="title"
                item-value="value"
                variant="outlined"
                density="comfortable"
                hide-details
                :disabled="!settings.includedColumns.includes('DURATION_TIME')"
              >
                <template #item="{ props: itemProps, item }">
                  <v-list-item v-bind="itemProps" class="duration-option">
                    <template #title>
                      <span class="duration-option-label">
                        <span class="duration-option-time">{{ item.title }}</span>
                        <span class="duration-option-hint">&nbsp;({{ t(`reports.export.durationHint.${item.value}`) }})</span>
                      </span>
                    </template>
                  </v-list-item>
                </template>
                <template #selection>
                  <span class="duration-selection">
                    <span class="duration-option-time">{{ durationPreview }}</span>
                    <span class="duration-option-hint">&nbsp;({{ t(`reports.export.durationHint.${settings.durationFormatter}`) }})</span>
                  </span>
                </template>
              </v-select>
            </FormControls>
          </section>
        </div>
      </template>
      <template #actions>
        <DialogActions layout="form">
          <BaseButton kind="secondary" :disabled="isExporting" @click="emit('update:modelValue', false)">
            {{ t('common.cancel') }}
          </BaseButton>
          <BaseButton :loading="isExporting" :disabled="!canExport" @click="exportReport">
            {{ t('reports.export.generateReport') }}
          </BaseButton>
        </DialogActions>
      </template>
    </DialogFrame>
  </v-dialog>
</template>

<style scoped>
.title-icon { display: grid; place-items: center; width: 36px; height: 36px; border-radius: var(--radius-control); color: var(--text-secondary); background: var(--surface-elevated); }
.period-panel { padding: 0; }
.period-heading { display: flex; align-items: center; gap: var(--space-2); color: var(--text-secondary); font-size: var(--type-secondary-size); font-weight: 500; }
.period-heading :deep(.v-icon) { color: var(--text-secondary); }
.period-range { display: block; margin-top: var(--space-1); color: var(--text-primary); font-size: var(--type-section-size); font-weight: 700; letter-spacing: 0.025em; font-variant-numeric: tabular-nums; }
.filters-section { border: 1px solid var(--border); border-radius: var(--radius-control); background: color-mix(in srgb, var(--surface-elevated) 62%, var(--surface)); }
.filter-toggle { display: flex; align-items: center; gap: 8px; width: 100%; min-height: 44px; padding: 0 12px; border: 0; border-radius: 10px; background: transparent; color: var(--text-primary); font: inherit; font-size: var(--type-control-size); font-weight: 600; text-align: left; cursor: pointer; }
.filter-toggle:hover { background: var(--surface-hover-overlay); }
.filter-toggle:focus-visible { outline: 2px solid var(--primary); outline-offset: -2px; }
.filter-toggle :deep(.v-icon:first-child) { color: var(--primary); }
.filter-count { display: inline-flex; align-items: center; justify-content: center; min-width: 22px; height: 20px; padding: 0 7px; border-radius: 999px; background: rgba(var(--v-theme-primary), 0.14); color: var(--primary); font-size: 0.7rem; font-weight: 700; font-variant-numeric: tabular-nums; line-height: 1; }
.filter-spacer { flex: 1 1 auto; }
.no-filters { margin: 0; padding: 10px 12px; color: var(--text-secondary); font-size: var(--type-control-size); }
.filter-groups { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); align-items: start; gap: var(--space-3) var(--space-4); margin-top: 2px; padding: var(--space-3); border-top: 1px solid var(--border); }
.filter-group { min-width: 0; }
.filter-group h4 { display: flex; align-items: center; gap: 6px; margin: 0 0 6px; color: var(--text-secondary); font-size: 0.76rem; font-weight: 700; text-transform: uppercase; letter-spacing: 0.04em; }
.filter-group h4 :deep(.v-icon) { font-size: 16px; }
.filter-chips { display: flex; flex-wrap: wrap; gap: 5px; }
.filter-chips :deep(.v-chip) { max-width: 100%; font-size: var(--type-secondary-size); }
.section-heading { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; margin-bottom: 9px; }
.section-heading h3 { display: flex; align-items: center; gap: 8px; margin: 0; color: var(--text-primary); font-size: var(--type-card-size); font-weight: 700; }
.section-heading h3 :deep(.v-icon) { color: var(--text-secondary); font-size: var(--type-section-size); }
.section-heading > span { color: var(--text-secondary); font-size: var(--type-secondary-size); text-align: right; }
.columns-heading { display: flex; flex-direction: column; align-items: flex-start; gap: var(--space-1); margin-bottom: var(--space-2); }
.columns-heading h3 { display: flex; align-items: center; gap: var(--space-2); margin: 0; color: var(--text-primary); font-size: var(--type-card-size); font-weight: 700; }
.columns-heading h3 :deep(.v-icon) { color: var(--text-secondary); font-size: var(--type-section-size); }
.columns-heading > span { color: var(--text-secondary); font-size: var(--type-secondary-size); text-align: left; }
.column-groups { display: grid; gap: 8px; }
.column-group { min-width: 0; padding-block: var(--space-2); }
.column-group + .column-group { border-top: 1px solid var(--border); }
.column-group-title { margin: 0 0 var(--space-2); color: var(--text-secondary); font-size: var(--type-secondary-size); font-weight: 600; }
.column-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: var(--space-2); }
.column-card { position: relative; display: flex; align-items: center; gap: var(--space-2); min-width: 0; min-height: 48px; padding: 8px 34px 8px 11px; border: 1px solid var(--border); border-radius: var(--radius-control); background: var(--surface); color: var(--text-primary); text-align: left; font: inherit; font-size: var(--type-control-size); cursor: pointer; transition: background-color 0.15s, border-color 0.15s; }
.column-card:hover { border-color: var(--text-secondary); background: var(--surface); }
.column-card:focus-visible { outline: 2px solid var(--primary); outline-offset: 2px; }
.column-card.is-selected { border-color: color-mix(in srgb, var(--primary) 46%, var(--border)); background: color-mix(in srgb, var(--primary) 10%, var(--surface)); }
.column-card > :first-child { flex: 0 0 auto; color: var(--text-secondary); }
.column-card.is-selected > :first-child { color: var(--primary); }
.column-card > span { min-width: 0; line-height: 1.25; }
.column-check { position: absolute; right: 10px; color: var(--text-secondary); }
.column-card > .column-order { position: absolute; right: 9px; display: grid; place-items: center; width: 18px; min-width: 18px; height: 18px; padding: 0; box-sizing: border-box; border-radius: 50%; background: rgba(var(--v-theme-primary), 0.18); color: var(--primary); font-size: 0.72rem; font-weight: 700; font-variant-numeric: tabular-nums; line-height: 1; }
.duration-heading { margin-bottom: 8px; }
.duration-section :deep(.v-select__selection) { flex-shrink: 0; white-space: nowrap; }
.duration-section :deep(.v-field__input) { flex-wrap: nowrap; }
.duration-selection { display: inline-flex; align-items: baseline; min-width: max-content; white-space: nowrap; }
.duration-section :deep(.duration-option-label) { display: flex; align-items: baseline; white-space: nowrap; }
.duration-section :deep(.duration-option-time) { font-family: var(--v-font-body); font-size: var(--type-control-size); font-variant-numeric: tabular-nums; }
.duration-section :deep(.duration-option-hint) { color: var(--text-secondary); font-family: inherit; font-size: 0.88rem; }
@media (max-width: 600px) { .filter-groups { grid-template-columns: 1fr; } .column-grid { grid-template-columns: 1fr; } .section-heading > span { max-width: 45%; } .period-range { font-size: 1.12rem; } }
</style>
