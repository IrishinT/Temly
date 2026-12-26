<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import type { ReportTreeNodeDto } from '../../types'
import ReportTreeNode from './ReportTreeNode.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'

const props = withDefaults(defineProps<{
  roots: ReportTreeNodeDto[]
  isLoading: boolean
  uiKitDemo?: boolean
  expandAllTrigger?: number
  collapseAllTrigger?: number
}>(), { uiKitDemo: false })

const { t } = useI18n()
</script>

<template>
  <div class="report-tree-container">
    <LoadingIndicator v-if="isLoading && props.uiKitDemo" />
    <v-skeleton-loader v-else-if="isLoading" type="list-item-two-line@5" class="pa-4 border rounded-xl bg-surface" />

    <EmptyState
      v-else-if="roots.length === 0"
      :class="props.uiKitDemo ? 'ui-kit-empty-state' : undefined"
      icon="mdi-file-chart-outline"
      :title="t('reports.empty')"
      :subtitle="t('reports.tree.emptyHint')"
    />

    <v-card v-else :class="['pa-2 border rounded-xl bg-surface overflow-hidden', props.uiKitDemo && 'ui-kit-report-tree']" elevation="0">
      <div class="d-flex flex-column">
        <ReportTreeNode
          v-for="root in roots"
          :key="String(root.id ?? '') + String(root.label ?? '') + root.dimension"
          :node="root"
          :level="0"
          :ui-kit-demo="props.uiKitDemo"
          :expand-all-trigger="expandAllTrigger"
          :collapse-all-trigger="collapseAllTrigger"
        />
      </div>
    </v-card>
  </div>
</template>

<style scoped>
.bg-surface { background: var(--ui-kit-surface) !important; border-color: var(--ui-kit-border) !important; }
</style>
