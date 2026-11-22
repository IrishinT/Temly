<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import type { ReportTreeNodeDto } from '../../types'
import ReportTreeNode from './ReportTreeNode.vue'
import EmptyState from '@/common/components/EmptyState.vue'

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
    <v-skeleton-loader v-if="isLoading" type="list-item-two-line@5" class="pa-4 border rounded-xl bg-surface" />

    <EmptyState
      v-else-if="roots.length === 0"
      icon="mdi-file-chart-outline"
      :title="t('reports.empty')"
      :subtitle="t('reports.tree.emptyHint')"
    />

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
