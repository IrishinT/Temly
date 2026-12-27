<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import BaseButton from '@/common/components/BaseButton.vue'
import type { ReportDimension } from '../../types'

const props = defineProps<{
  modelValue: ReportDimension[]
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
    <div class="flex-grow-1 d-flex align-center flex-wrap ga-2 min-w-0">
      <template v-for="(dim, index) in modelValue" :key="dim + '-' + index">
        <v-icon v-if="index > 0" icon="mdi-arrow-right" size="16" class="text-medium-emphasis opacity-60 flex-shrink-0" />

        <v-menu location="bottom start" offset="6">
          <template #activator="{ props: menuProps }">
            <div class="dimension-chip d-flex align-center border rounded-lg overflow-hidden" v-bind="menuProps">
              <div class="d-flex align-center ga-2 px-3 py-1 chip-content cursor-pointer">
                <v-icon :icon="DIMENSION_META[dim].icon" size="16" class="text-medium-emphasis" />
                <span class="ui-type-control">{{ t(DIMENSION_META[dim].label) }}</span>
                <v-icon icon="mdi-chevron-down" size="14" class="text-medium-emphasis ml-1 opacity-70" />
              </div>

              <v-tooltip v-if="modelValue.length > 1" :text="t('common.delete')">
                <template #activator="{ props: tooltipProps }">
                  <BaseButton v-bind="tooltipProps" kind="ghost" compact size="small" icon="mdi-close" :aria-label="t('common.delete')" @click.stop="removeDimension(index)" />
                </template>
              </v-tooltip>

            </div>
          </template>

          <v-list density="compact" class="selection-menu ui-type-menu" min-width="160">
            <v-list-item v-for="available in availableDimensions" :key="available" :prepend-icon="DIMENSION_META[available].icon" :active="available === dim" color="primary" @click="selectDimensionForIndex(index, available)">
              <v-list-item-title class="font-weight-medium">{{ t(DIMENSION_META[available].label) }}</v-list-item-title>
            </v-list-item>
          </v-list>
        </v-menu>
      </template>

      <v-menu v-if="unusedDimensions.length > 0" location="bottom start" offset="6">
        <template #activator="{ props: addMenuProps }">
          <v-tooltip :text="t('reports.addLevel')">
            <template #activator="{ props: tooltipProps }">
              <BaseButton v-bind="{ ...tooltipProps, ...addMenuProps }" kind="outlined" compact size="small" icon="mdi-plus" color="primary" :aria-label="t('reports.addLevel')" class="ml-1" />
            </template>
          </v-tooltip>

        </template>

        <v-list density="compact" class="selection-menu ui-type-menu" min-width="160">
          <v-list-item v-for="unused in unusedDimensions" :key="unused" :prepend-icon="DIMENSION_META[unused].icon" @click="addDimension(unused)">
            <v-list-item-title class="font-weight-medium">{{ t(DIMENSION_META[unused].label) }}</v-list-item-title>
          </v-list-item>
        </v-list>
      </v-menu>
    </div>

    <div class="d-flex align-center ga-3 flex-shrink-0 ml-auto">
      <div class="expand-controls-group d-flex align-center border rounded-lg">
        <v-tooltip :text="t('reports.summary.expandAll')">
          <template #activator="{ props: tooltipProps }">
            <BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-unfold-more-horizontal" :aria-label="t('reports.summary.expandAll')" @click="emit('expand-all')" />
          </template>
        </v-tooltip>

        <div class="group-divider"></div>

        <v-tooltip :text="t('reports.summary.collapseAll')">
          <template #activator="{ props: tooltipProps }">
            <BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-unfold-less-horizontal" :aria-label="t('reports.summary.collapseAll')" @click="emit('collapse-all')" />
          </template>
        </v-tooltip>

      </div>
    </div>
  </v-card>
</template>

<style scoped>
.dimension-chip { height: 36px; border-radius: var(--radius-control); }
.dimension-chip:hover { border-color: var(--control-border); }
.chip-content { height: 100%; }
.chip-content:hover { background: var(--surface-hover-overlay); }
.expand-controls-group { padding: var(--space-1); }
.group-divider { width: 1px; height: var(--space-4); background: var(--border); }
.min-w-0 { min-width: 0; }
</style>
