<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import UiKitButton from '@/common/components/UiKitButton.vue'
import type { ReportDimension } from '../../types'

const props = defineProps<{
  modelValue: ReportDimension[]
  uiKitDemo?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: ReportDimension[]): void
  (e: 'expand-all'): void
  (e: 'collapse-all'): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

const DIMENSION_META: Record<ReportDimension, { icon: string; label: string }> = {
  CLIENT: { icon: 'mdi-domain', label: 'reports.dimensions.client' },
  PROJECT: { icon: 'mdi-folder-outline', label: 'reports.dimensions.project' },
  USER: { icon: 'mdi-account-outline', label: 'reports.dimensions.user' },
  DATE: { icon: 'mdi-calendar-outline', label: 'reports.dimensions.date' },
  DESCRIPTION: { icon: 'mdi-text-box-outline', label: 'reports.dimensions.description' }
}

const availableDimensions = computed<ReportDimension[]>(() => {
  const all: ReportDimension[] = ['CLIENT', 'PROJECT', 'USER', 'DATE', 'DESCRIPTION']
  const canSeeOthers = workspaceStore.canViewTeamAnalytics
  return canSeeOthers ? all : all.filter(d => d !== 'USER')
})

const unusedDimensions = computed(() => {
  return availableDimensions.value.filter(d => !props.modelValue.includes(d))
})

function selectDimensionForIndex(targetIndex: number, newDim: ReportDimension) {
  const currentDim = props.modelValue[targetIndex]
  if (currentDim === newDim) return

  const next = [...props.modelValue]
  const existingIndex = next.indexOf(newDim)

  if (existingIndex !== -1) {
    next[existingIndex] = currentDim
    next[targetIndex] = newDim
  } else {
    next[targetIndex] = newDim
  }

  emit('update:modelValue', next)
}

function addDimension(dim: ReportDimension) {
  emit('update:modelValue', [...props.modelValue, dim])
}

function removeDimension(index: number) {
  if (props.modelValue.length <= 1) return
  const next = [...props.modelValue]
  next.splice(index, 1)
  emit('update:modelValue', next)
}
</script>

<template>
  <v-card class="pipeline-panel pa-3 px-4 rounded-xl border d-flex align-center justify-space-between flex-wrap ga-3" elevation="0">
    <div class="ui-kit-pipeline-dimensions d-flex align-center flex-wrap ga-2 min-w-0">
      <template v-for="(dim, index) in modelValue" :key="dim + '-' + index">
        <v-icon v-if="index > 0" icon="mdi-arrow-right" size="16" class="text-medium-emphasis opacity-60 flex-shrink-0" />

        <v-menu location="bottom start" offset="6">
          <template #activator="{ props: menuProps }">
            <div class="dimension-chip d-flex align-center border rounded-lg overflow-hidden" v-bind="menuProps">
              <div class="d-flex align-center ga-2 px-3 py-1 chip-content cursor-pointer">
                <v-icon :icon="DIMENSION_META[dim].icon" size="16" class="text-primary" />
                <span class="text-body-2 font-weight-medium text-h">{{ t(DIMENSION_META[dim].label) }}</span>
                <v-icon icon="mdi-chevron-down" size="14" class="text-medium-emphasis ml-1 opacity-70" />
              </div>

              <v-tooltip v-if="props.uiKitDemo && modelValue.length > 1" :text="t('common.delete')">
                <template #activator="{ props: tooltipProps }">
                  <UiKitButton v-bind="tooltipProps" kind="ghost" compact size="small" icon="mdi-close" :aria-label="t('common.delete')" @click.stop="removeDimension(index)" />
                </template>
              </v-tooltip>
              <button v-else-if="modelValue.length > 1" type="button" class="delete-btn px-2" @click.stop="removeDimension(index)">
                <v-icon icon="mdi-close" size="14" />
              </button>
            </div>
          </template>

          <v-list density="compact" class="bg-surface border rounded-lg py-1" min-width="160">
            <v-list-item v-for="available in availableDimensions" :key="available" :prepend-icon="DIMENSION_META[available].icon" :active="available === dim" color="primary" @click="selectDimensionForIndex(index, available)">
              <v-list-item-title class="font-weight-medium">{{ t(DIMENSION_META[available].label) }}</v-list-item-title>
            </v-list-item>
          </v-list>
        </v-menu>
      </template>

      <v-menu v-if="unusedDimensions.length > 0" location="bottom start" offset="6">
        <template #activator="{ props: addMenuProps }">
          <v-tooltip v-if="props.uiKitDemo" :text="t('reports.addLevel')">
            <template #activator="{ props: tooltipProps }">
              <UiKitButton v-bind="{ ...tooltipProps, ...addMenuProps }" kind="outlined" compact size="small" icon="mdi-plus" color="primary" :aria-label="t('reports.addLevel')" class="ml-1" />
            </template>
          </v-tooltip>
          <v-btn v-else v-bind="addMenuProps" size="small" variant="outlined" class="add-btn rounded-lg ml-1" :title="t('reports.addLevel')">
            <v-icon icon="mdi-plus" color="primary" />
          </v-btn>
        </template>

        <v-list density="compact" class="bg-surface border rounded-lg py-1" min-width="160">
          <v-list-item v-for="unused in unusedDimensions" :key="unused" :prepend-icon="DIMENSION_META[unused].icon" @click="addDimension(unused)">
            <v-list-item-title class="font-weight-medium">{{ t(DIMENSION_META[unused].label) }}</v-list-item-title>
          </v-list-item>
        </v-list>
      </v-menu>
    </div>

    <div class="ui-kit-pipeline-controls d-flex align-center ga-3 flex-shrink-0 ml-auto">
      <div class="expand-controls-group d-flex align-center border rounded-lg">
        <v-tooltip v-if="props.uiKitDemo" :text="t('reports.summary.expandAll')">
          <template #activator="{ props: tooltipProps }">
            <UiKitButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-unfold-more-horizontal" :aria-label="t('reports.summary.expandAll')" @click="emit('expand-all')" />
          </template>
        </v-tooltip>
        <v-btn v-else icon="mdi-unfold-more-horizontal" variant="text" size="small" color="medium-emphasis" :title="t('reports.summary.expandAll')" class="compact-action-btn" @click="emit('expand-all')" />

        <div class="group-divider"></div>

        <v-tooltip v-if="props.uiKitDemo" :text="t('reports.summary.collapseAll')">
          <template #activator="{ props: tooltipProps }">
            <UiKitButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-unfold-less-horizontal" :aria-label="t('reports.summary.collapseAll')" @click="emit('collapse-all')" />
          </template>
        </v-tooltip>
        <v-btn v-else icon="mdi-unfold-less-horizontal" variant="text" size="small" color="medium-emphasis" :title="t('reports.summary.collapseAll')" class="compact-action-btn" @click="emit('collapse-all')" />
      </div>
    </div>
  </v-card>
</template>

<style scoped>
.pipeline-panel { background: var(--ui-kit-surface) !important; border-color: var(--ui-kit-border) !important; min-height: 58px; }
.bg-surface { background: var(--ui-kit-surface) !important; }
.text-primary { color: var(--ui-kit-primary) !important; }
.text-h { color: var(--ui-kit-text-primary); }

.dimension-chip { background: var(--ui-kit-surface); border-color: var(--ui-kit-border) !important; height: 36px; transition: all 0.2s ease; }
.dimension-chip:hover { border-color: rgba(255, 255, 255, 0.35) !important; }

.chip-content { height: 100%; transition: background 0.15s; }
.chip-content:hover { background: rgba(255, 255, 255, 0.04); }

.delete-btn { height: 100%; background: transparent; border: none; border-left: 1px solid var(--ui-kit-border); color: var(--ui-kit-text-secondary); cursor: pointer; display: flex; align-items: center; justify-content: center; transition: all 0.15s; }
.delete-btn:hover { background: rgba(239, 68, 68, 0.15); color: #ef4444; }

.add-btn { width: 36px !important; min-width: 36px !important; height: 36px !important; min-height: 36px !important; padding: 0 !important; border: 1px solid var(--ui-kit-border) !important; border-radius: 8px !important; background: transparent !important; box-shadow: none !important; color: var(--ui-kit-text-secondary) !important; transition: background-color 0.15s ease, border-color 0.15s ease; }
.add-btn:hover { border-color: rgba(255, 255, 255, 0.35) !important; background: rgba(255, 255, 255, 0.04) !important; }
.cursor-pointer { cursor: pointer; }

.expand-controls-group {
  background: var(--ui-kit-surface);
  border-color: var(--ui-kit-border) !important;
  height: 38px;
  padding: 0 2px;
}

.compact-action-btn {
  width: 32px !important;
  height: 32px !important;
  border-radius: 6px !important;
}

.compact-action-btn:hover {
  background: rgba(255, 255, 255, 0.06);
  color: var(--ui-kit-text-primary) !important;
}

.group-divider {
  width: 1px;
  height: 16px;
  background: var(--ui-kit-border);
  opacity: 0.6;
}

</style>
