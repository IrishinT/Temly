<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import type { ReportTreeNodeDto } from '../../types'
import ReportTreeNode from './ReportTreeNode.vue'

defineProps<{
  roots: ReportTreeNodeDto[]
  isLoading: boolean
  expandAllTrigger?: number
  collapseAllTrigger?: number
}>()

const { t } = useI18n()
</script>

<template>
  <div class="report-tree-container">
    <v-card v-if="isLoading" class="pa-8 border rounded-xl bg-surface text-center" elevation="0">
      <v-progress-circular indeterminate color="primary" size="32" class="mb-3" />
      <p class="text-medium-emphasis mb-0">{{ t('reports.loading') }}</p>
    </v-card>

    <v-card v-else-if="roots.length === 0" class="pa-10 border rounded-xl bg-surface text-center" elevation="0">
      <v-icon icon="mdi-file-chart-outline" size="48" class="text-medium-emphasis mb-3 opacity-50" />
      <p class="text-h6 font-weight-bold mb-1">{{ t('reports.empty') }}</p>
      <p class="text-caption text-medium-emphasis mb-0">Попробуйте изменить период дат или сбросить фильтры</p>
    </v-card>

    <v-card v-else class="pa-2 border rounded-xl bg-surface overflow-hidden" elevation="0">
      <div class="d-flex flex-column">
        <ReportTreeNode
          v-for="root in roots"
          :key="String(root.id ?? '') + String(root.label ?? '') + root.dimension"
          :node="root"
          :level="0"
          :expand-all-trigger="expandAllTrigger"
          :collapse-all-trigger="collapseAllTrigger"
        />
      </div>
    </v-card>
  </div>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; border-color: var(--border) !important; }
</style>