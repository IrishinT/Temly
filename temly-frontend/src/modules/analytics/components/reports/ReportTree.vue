<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import type { ReportTreeNodeDto } from '../../types'
import ReportTreeNode from './ReportTreeNode.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import BaseButton from '@/common/components/BaseButton.vue'

const props = withDefaults(defineProps<{
  roots: ReportTreeNodeDto[]
  isLoading: boolean
  isError?: boolean
  errorMessage?: string
  canRetry?: boolean
  expandAllTrigger?: number
  collapseAllTrigger?: number
}>(), { isError: false, canRetry: true })
const emit = defineEmits<{ (e: 'retry'): void }>()

const { t } = useI18n()
</script>

<template>
  <div class="report-tree-container">
    <LoadingIndicator v-if="isLoading" />

    <EmptyState v-else-if="props.isError" icon="mdi-alert-circle-outline" :title="t('reports.summary.error')" :subtitle="props.errorMessage">
      <template v-if="props.canRetry" #actions>
        <BaseButton kind="outlined" prepend-icon="mdi-refresh" @click="emit('retry')">{{ t('common.retry') }}</BaseButton>
      </template>
    </EmptyState>

    <EmptyState
      v-else-if="roots.length === 0" size="section"
      icon="mdi-file-chart-outline"
      :title="t('reports.empty')"
      :subtitle="t('reports.tree.emptyHint')"
    />

    <v-card v-else class="pa-2 border rounded-xl overflow-hidden" elevation="0">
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
