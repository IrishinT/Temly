<script setup lang="ts">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import type { ReportNode } from '../types'
import ReportTreeNode from './ReportTreeNode.vue'
import ReportSummaryHeader from './ReportSummaryHeader.vue'

defineProps<{
  roots: ReportNode[]
  grandTotalSeconds: number
  totalEntriesCount: number
  isLoading: boolean
  isExporting?: boolean
}>()

const emit = defineEmits<{
  (e: 'export'): void
}>()

const { t } = useI18n()

const expandAllTrigger = ref(false)
const collapseAllTrigger = ref(false)

function onExpandAll() {
  expandAllTrigger.value = !expandAllTrigger.value
}

function onCollapseAll() {
  collapseAllTrigger.value = !collapseAllTrigger.value
}
</script>

<template>
  <div class="report-tree-container">
    <!-- Сводная шапка с показателями -->
    <ReportSummaryHeader
      v-if="roots.length > 0 || !isLoading"
      :total-seconds="grandTotalSeconds"
      :entries-count="totalEntriesCount"
      :is-exporting="isExporting"
      @expand-all="onExpandAll"
      @collapse-all="onCollapseAll"
      @export="emit('export')"
    />

    <!-- Состояние загрузки -->
    <v-card v-if="isLoading" class="pa-8 border rounded-xl bg-surface text-center" elevation="0">
      <v-progress-circular indeterminate color="primary" size="32" class="mb-3" />
      <p class="text-medium-emphasis mb-0">{{ t('reports.loading') }}</p>
    </v-card>

    <!-- Пустое состояние -->
    <v-card v-else-if="roots.length === 0" class="pa-10 border rounded-xl bg-surface text-center" elevation="0">
      <v-icon icon="mdi-file-chart-outline" size="48" class="text-medium-emphasis mb-3 opacity-50" />
      <p class="text-h6 font-weight-bold mb-1">{{ t('reports.empty') }}</p>
      <p class="text-caption text-medium-emphasis mb-0">Попробуйте изменить период дат или сбросить фильтры</p>
    </v-card>

    <!-- Дерево отчета -->
    <v-card v-else class="pa-2 border rounded-xl bg-surface overflow-hidden" elevation="0">
      <div class="d-flex flex-column">
        <ReportTreeNode
          v-for="root in roots"
          :key="(root.id ?? '') + root.label + root.dimension"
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
.bg-surface {
  background: var(--code-bg) !important;
  border-color: var(--border) !important;
}
</style>